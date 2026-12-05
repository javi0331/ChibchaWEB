package co.edu.udistrital.chibchaweb.mod06.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioEmpleado;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.LineaCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.servicio.ServicioCobro;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.RepositorioLiquidacionComision;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

abstract class BaseIntegracionComision {

    private static final AtomicInteger CONSECUTIVO = new AtomicInteger(1);

    @Autowired
    protected ServicioComision servicioComision;

    @Autowired
    protected ServicioCobro servicioCobro;

    @Autowired
    protected RepositorioDistribuidor repositorioDistribuidor;

    @Autowired
    protected RepositorioEmpleado repositorioEmpleado;

    @Autowired
    protected RepositorioOrdenCobro repositorioOrden;

    @Autowired
    protected RepositorioLiquidacionComision repositorioLiquidacion;

    @Autowired
    protected TransactionTemplate transaccion;

    @PersistenceContext
    protected EntityManager entityManager;

    protected Fecha hoy() {
        return FechaHora.ahora().getFecha();
    }

    protected Integer distribuidor(boolean premium) {
        int n = CONSECUTIVO.getAndIncrement();
        return transaccion.execute(estado -> {
            Distribuidor distribuidor = repositorioDistribuidor.guardar(new Distribuidor("9077" + String.format("%05d", n),
                    "Cheque Prueba " + n, "Contacto " + n, "cheque.prueba" + n + "@dist.co", "+576011234567",
                    new Direccion("Calle 100 # 15-20", "Bogota", "Cundinamarca", "110111", "CO"), "Beneficiario Cheque " + n + " SAS",
                    new TarjetaVisa("4111111111111111", "CHEQUE PRUEBA", 12, hoy().getAnio() + 3)));
            if (premium) {
                distribuidor.recalcularCategoria(-1, hoy());
                repositorioDistribuidor.actualizar(distribuidor);
            }
            return distribuidor.getId();
        });
    }

    protected Integer empleado(String documento, String correo) {
        return transaccion.execute(estado -> repositorioEmpleado.guardar(new Empleado(TipoDocumento.CC, documento,
                "Rosa", "Aprobadora", correo, "+573001112299", "Responsable", "Financiera", new Fecha(2026, 3, 1))).getId());
    }

    protected void pagar(Integer idDistribuidor, String valor) {
        Fecha vence = hoy();
        LocalDate plazo = LocalDate.of(vence.getAnio(), vence.getMes(), vence.getDia()).plusDays(15);
        Integer idOrden = transaccion.execute(estado -> {
            Distribuidor pagador = repositorioDistribuidor.buscarPorId(idDistribuidor).orElseThrow();
            SitioWeb sitio = entityManager.createQuery("select s from SitioWeb s order by s.id", SitioWeb.class)
                    .setMaxResults(1).getSingleResult();
            LineaCobro linea = new LineaCobro(sitio, new Periodo(new Fecha(2026, 1, 1), new Fecha(2026, 3, 31)),
                    new Dinero(new BigDecimal(valor), "COP"), "Chibcha-Oro trimestral");
            return repositorioOrden.guardar(new OrdenCobro(repositorioOrden.siguienteNumero(), pagador, hoy(),
                    new Fecha(plazo.getYear(), plazo.getMonthValue(), plazo.getDayOfMonth()), linea)).getId();
        });
        assertEquals(EstadoPago.APROBADO, servicioCobro.cobrarOrden(idOrden).orElseThrow().getEstado());
    }

    protected LiquidacionComision liquidacionDe(Integer idDistribuidor, Periodo periodo) {
        return transaccion.execute(estado -> repositorioLiquidacion.buscarPorDistribuidor(idDistribuidor).stream()
                .filter(l -> l.getPeriodo().getInicio().equals(periodo.getInicio()))
                .findFirst().orElse(null));
    }

    protected Integer liquidacionCalculada(Integer idDistribuidor, String base, Periodo periodo) {
        return transaccion.execute(estado -> {
            Distribuidor distribuidor = repositorioDistribuidor.buscarPorId(idDistribuidor).orElseThrow();
            LiquidacionComision liquidacion = new LiquidacionComision(repositorioLiquidacion.siguienteNumero(),
                    distribuidor, periodo, 10, new Dinero(new BigDecimal(base), "COP"), hoy());
            liquidacion.calcular(new co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComisionBasica());
            return repositorioLiquidacion.guardar(liquidacion).getId();
        });
    }
}
