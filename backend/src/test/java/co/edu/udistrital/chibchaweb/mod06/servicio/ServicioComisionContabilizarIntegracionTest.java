package co.edu.udistrital.chibchaweb.mod06.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioDistribuidor;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.LineaCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.servicio.ServicioCobro;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebascontabilizarbase;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@Transactional
class ServicioComisionContabilizarIntegracionTest {

    private static final String APROBADA = "4111111111111111";
    private static final String FONDOS_INSUFICIENTES = "4000000000000002";
    private static final AtomicInteger CONSECUTIVO = new AtomicInteger(1);

    @Autowired
    private ServicioComision servicioComision;

    @Autowired
    private ServicioCobro servicioCobro;

    @Autowired
    private RepositorioDistribuidor repositorioDistribuidor;

    @Autowired
    private RepositorioOrdenCobro repositorioOrden;

    @PersistenceContext
    private EntityManager entityManager;

    private Fecha hoy() {
        return FechaHora.ahora().getFecha();
    }

    private static Fecha masDias(Fecha fecha, int dias) {
        LocalDate resultado = LocalDate.of(fecha.getAnio(), fecha.getMes(), fecha.getDia()).plusDays(dias);
        return new Fecha(resultado.getYear(), resultado.getMonthValue(), resultado.getDayOfMonth());
    }

    private Periodo soloHoy() {
        return new Periodo(hoy(), hoy());
    }

    private Distribuidor distribuidor(String numeroTarjeta) {
        int n = CONSECUTIVO.getAndIncrement();
        return repositorioDistribuidor.guardar(new Distribuidor("9055" + String.format("%05d", n),
                "Comision Prueba " + n, "Contacto " + n, "comision.prueba" + n + "@dist.co", "+576011234567",
                new Direccion("Calle 100 # 15-20", "Bogota", "Cundinamarca", "110111", "CO"), "Comision Prueba SAS",
                new TarjetaVisa(numeroTarjeta, "COMISION PRUEBA", 12, hoy().getAnio() + 3)));
    }

    private OrdenCobro orden(Distribuidor pagador, String valor) {
        SitioWeb sitio = entityManager.createQuery("select s from SitioWeb s order by s.id", SitioWeb.class)
                .setMaxResults(1).getSingleResult();
        LineaCobro linea = new LineaCobro(sitio, new Periodo(new Fecha(2026, 1, 1), new Fecha(2026, 3, 31)),
                new Dinero(new BigDecimal(valor), "COP"), "Chibcha-Oro trimestral");
        OrdenCobro orden = repositorioOrden.guardar(new OrdenCobro(repositorioOrden.siguienteNumero(), pagador,
                hoy(), masDias(hoy(), 15), linea));
        entityManager.flush();
        return orden;
    }

    @Test
    void contabilizaLaBaseConLosPagosAprobadosRealesDelDistribuidor() {
        Distribuidor distribuidor = distribuidor(APROBADA);
        assertEquals(EstadoPago.APROBADO,
                servicioCobro.cobrarOrden(orden(distribuidor, "3000000.50").getId()).orElseThrow().getEstado());
        assertEquals(EstadoPago.APROBADO,
                servicioCobro.cobrarOrden(orden(distribuidor, "2235999.50").getId()).orElseThrow().getEstado());

        LiquidacionComision liquidacion = servicioComision.contabilizarBase(distribuidor.getId(), soloHoy());

        assertEquals(EstadoLiquidacion.CONTABILIZADA, liquidacion.getEstado());
        assertEquals(new BigDecimal("5236000.00"), liquidacion.getBaseComision().getMonto());
        assertEquals(0, liquidacion.getNumeroDominios());
        assertEquals(distribuidor.getId(), liquidacion.getDistribuidor().getId());
        assertTrue(liquidacion.getNumero().matches("LQ-[0-9]{4}-[0-9]{4}"));
    }

    @Test
    void losPagosRechazadosYLosDeOtroPeriodoNoEntranEnLaBase() {
        Distribuidor distribuidor = distribuidor(FONDOS_INSUFICIENTES);
        assertEquals(EstadoPago.RECHAZADO,
                servicioCobro.cobrarOrden(orden(distribuidor, "100000.00").getId()).orElseThrow().getEstado());

        LiquidacionComision hoy = servicioComision.contabilizarBase(distribuidor.getId(), soloHoy());
        assertEquals(new BigDecimal("0.00"), hoy.getBaseComision().getMonto());

        LocalDate ayer = LocalDate.of(hoy().getAnio(), hoy().getMes(), hoy().getDia()).minusDays(1);
        Fecha fechaAyer = new Fecha(ayer.getYear(), ayer.getMonthValue(), ayer.getDayOfMonth());
        LiquidacionComision otroDia = servicioComision.contabilizarBase(distribuidor.getId(),
                new Periodo(fechaAyer, fechaAyer));
        assertEquals(new BigDecimal("0.00"), otroDia.getBaseComision().getMonto());
    }

    @Test
    void noPermiteDosLiquidacionesDelMismoPeriodoParaElMismoDistribuidor() {
        Distribuidor distribuidor = distribuidor(APROBADA);
        servicioComision.contabilizarBase(distribuidor.getId(), soloHoy());

        assertThrows(IllegalStateException.class, () -> servicioComision.contabilizarBase(distribuidor.getId(), soloHoy()));
    }
}
