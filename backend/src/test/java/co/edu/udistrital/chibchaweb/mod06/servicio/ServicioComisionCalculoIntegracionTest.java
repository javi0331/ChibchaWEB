package co.edu.udistrital.chibchaweb.mod06.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.LineaCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.servicio.ServicioCobro;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.RepositorioLiquidacionComision;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebascalculocomision;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class ServicioComisionCalculoIntegracionTest {

    private static final String APROBADA = "4111111111111111";
    private static final AtomicInteger CONSECUTIVO = new AtomicInteger(1);

    @Autowired
    private ServicioComision servicioComision;

    @MockitoSpyBean
    private ServicioCobro servicioCobro;

    @Autowired
    private ServicioDistribuidor servicioDistribuidor;

    @Autowired
    private RepositorioDistribuidor repositorioDistribuidor;

    @Autowired
    private RepositorioOrdenCobro repositorioOrden;

    @Autowired
    private RepositorioLiquidacionComision repositorioLiquidacion;

    @Autowired
    private TransactionTemplate transaccion;

    @PersistenceContext
    private EntityManager entityManager;

    private Fecha hoy() {
        return FechaHora.ahora().getFecha();
    }

    private static Fecha masDias(Fecha fecha, int dias) {
        LocalDate resultado = LocalDate.of(fecha.getAnio(), fecha.getMes(), fecha.getDia()).plusDays(dias);
        return new Fecha(resultado.getYear(), resultado.getMonthValue(), resultado.getDayOfMonth());
    }

    private Integer distribuidor(boolean premium) {
        int n = CONSECUTIVO.getAndIncrement();
        return transaccion.execute(estado -> {
            Distribuidor distribuidor = repositorioDistribuidor.guardar(new Distribuidor("9066" + String.format("%05d", n),
                    "Calculo Prueba " + n, "Contacto " + n, "calculo.prueba" + n + "@dist.co", "+576011234567",
                    new Direccion("Calle 100 # 15-20", "Bogota", "Cundinamarca", "110111", "CO"), "Calculo Prueba SAS",
                    new TarjetaVisa(APROBADA, "CALCULO PRUEBA", 12, hoy().getAnio() + 3)));
            if (premium) {
                distribuidor.recalcularCategoria(-1, hoy());
                repositorioDistribuidor.actualizar(distribuidor);
            }
            return distribuidor.getId();
        });
    }

    private void pagar(Integer idDistribuidor, String valor) {
        Integer idOrden = transaccion.execute(estado -> {
            Distribuidor pagador = repositorioDistribuidor.buscarPorId(idDistribuidor).orElseThrow();
            SitioWeb sitio = entityManager.createQuery("select s from SitioWeb s order by s.id", SitioWeb.class)
                    .setMaxResults(1).getSingleResult();
            LineaCobro linea = new LineaCobro(sitio, new Periodo(new Fecha(2026, 1, 1), new Fecha(2026, 3, 31)),
                    new Dinero(new BigDecimal(valor), "COP"), "Chibcha-Oro trimestral");
            return repositorioOrden.guardar(new OrdenCobro(repositorioOrden.siguienteNumero(), pagador, hoy(),
                    masDias(hoy(), 15), linea)).getId();
        });
        assertEquals(EstadoPago.APROBADO, servicioCobro.cobrarOrden(idOrden).orElseThrow().getEstado());
    }

    private LiquidacionComision liquidacionDe(Integer idDistribuidor, Periodo periodo) {
        return transaccion.execute(estado -> repositorioLiquidacion.buscarPorDistribuidor(idDistribuidor).stream()
                .filter(l -> l.getPeriodo().getInicio().equals(periodo.getInicio()))
                .findFirst().orElse(null));
    }

    @Test
    void calculaLaComisionDeCadaCategoriaConLosPagosAprobadosRealesYNoRepiteElPeriodo() {
        Integer basico = distribuidor(false);
        Integer premium = distribuidor(true);
        pagar(basico, "3000000.50");
        pagar(basico, "2235999.50");
        pagar(premium, "9480000.00");
        Periodo periodo = new Periodo(hoy(), hoy());

        int calculadas = servicioComision.calcularComisiones(periodo);

        assertEquals(2, calculadas);
        LiquidacionComision deBasico = liquidacionDe(basico, periodo);
        assertEquals(EstadoLiquidacion.CALCULADA, deBasico.getEstado());
        assertEquals(CategoriaDistribuidor.BASICO, deBasico.getCategoriaAplicada());
        assertEquals(0, new BigDecimal("0.10").compareTo(deBasico.getTasaAplicada()));
        assertEquals(new BigDecimal("5236000.00"), deBasico.getBaseComision().getMonto());
        assertEquals(new BigDecimal("523600.00"), deBasico.getValorComision().getMonto());
        LiquidacionComision dePremium = liquidacionDe(premium, periodo);
        assertEquals(CategoriaDistribuidor.PREMIUM, dePremium.getCategoriaAplicada());
        assertEquals(0, new BigDecimal("0.15").compareTo(dePremium.getTasaAplicada()));
        assertEquals(new BigDecimal("9480000.00"), dePremium.getBaseComision().getMonto());
        assertEquals(new BigDecimal("1422000.00"), dePremium.getValorComision().getMonto());
        assertTrue(deBasico.getNumero().matches("LQ-[0-9]{4}-[0-9]{4}"));

        assertEquals(0, servicioComision.calcularComisiones(periodo));
        assertEquals(1, repositorioLiquidacion.buscarPorDistribuidor(basico).size());
    }

    @Test
    void siUnDistribuidorFallaSuLiquidacionSeRevierteYLosDemasSeCalculan() {
        Integer sano = distribuidor(false);
        Integer roto = distribuidor(false);
        pagar(sano, "1000000");
        Periodo periodo = new Periodo(hoy(), hoy());
        doThrow(new IllegalStateException("falla simulada")).when(servicioCobro)
                .calcularTotalFacturado(eq(roto), any());

        int calculadas = servicioComision.calcularComisiones(periodo);

        assertEquals(1, calculadas);
        assertEquals(EstadoLiquidacion.CALCULADA, liquidacionDe(sano, periodo).getEstado());
        assertEquals(List.of(), transaccion.execute(estado -> repositorioLiquidacion.buscarPorDistribuidor(roto)));
    }

    @Test
    void unPeriodoQueSolapaConUnaLiquidacionNoAnuladaSeRechazaYNoSeCuentaDosVeces() {
        Integer idDistribuidor = distribuidor(false);
        Periodo noviembre = new Periodo(new Fecha(2026, 11, 1), new Fecha(2026, 11, 30));
        Periodo solapado = new Periodo(new Fecha(2026, 11, 2), new Fecha(2026, 12, 31));
        Periodo siguiente = new Periodo(new Fecha(2026, 12, 1), new Fecha(2026, 12, 31));

        LiquidacionComision primera = servicioComision.contabilizarBase(idDistribuidor, noviembre);

        assertThrows(IllegalStateException.class, () -> servicioComision.contabilizarBase(idDistribuidor, solapado));
        servicioComision.calcularComisiones(solapado);
        assertEquals(1, transaccion.execute(estado -> repositorioLiquidacion.buscarPorDistribuidor(idDistribuidor)).size());

        transaccion.executeWithoutResult(estado -> repositorioLiquidacion.buscarPorId(primera.getId())
                .ifPresent(liquidacion -> {
                    liquidacion.anular();
                    repositorioLiquidacion.actualizar(liquidacion);
                }));
        assertEquals(EstadoLiquidacion.CONTABILIZADA,
                servicioComision.contabilizarBase(idDistribuidor, solapado).getEstado());
        assertThrows(IllegalStateException.class, () -> servicioComision.contabilizarBase(idDistribuidor, siguiente));
    }
}
