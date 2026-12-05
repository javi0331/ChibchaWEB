package co.edu.udistrital.chibchaweb.mod04.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.LineaCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasmod04;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@Transactional
class PersistenciaMod04Test {

    @Autowired
    private RepositorioOrdenCobro repositorioOrden;

    @Autowired
    private RepositorioSitioWeb repositorioSitioWeb;

    @Autowired
    private RepositorioCliente repositorioCliente;

    @PersistenceContext
    private EntityManager entityManager;

    private SitioWeb sitioSemilla() {
        return entityManager.createQuery("select s from SitioWeb s order by s.id", SitioWeb.class)
                .setMaxResults(1).getSingleResult();
    }

    private Cliente clienteSemilla() {
        return entityManager.createQuery("select c from Cliente c order by c.id", Cliente.class)
                .setMaxResults(1).getSingleResult();
    }

    private LineaCobro linea(String valor) {
        return new LineaCobro(sitioSemilla(), new Periodo(new Fecha(2026, 1, 1), new Fecha(2026, 3, 31)),
                new Dinero(new BigDecimal(valor), "COP"), "Chibcha-Oro trimestral");
    }

    @Test
    void laOrdenSeGuardaConLineasYPagosYSeRecuperaPorLasConsultas() {
        Cliente pagador = clienteSemilla();
        OrdenCobro orden = new OrdenCobro(repositorioOrden.siguienteNumero(), pagador, new Fecha(2026, 4, 1),
                new Fecha(2026, 4, 15), linea("100000.10"));
        orden.agregarLinea(linea("50000.30"));
        OrdenCobro guardada = repositorioOrden.guardar(orden);
        entityManager.flush();
        entityManager.clear();

        OrdenCobro leida = repositorioOrden.buscarPorId(guardada.getId()).orElseThrow();
        assertEquals(guardada.getNumero(), leida.getNumero());
        assertEquals(EstadoOrdenCobro.PENDIENTE, leida.getEstado());
        assertEquals(2, leida.getLineas().size());
        assertEquals(new BigDecimal("150000.40"), leida.calcularTotal().getMonto());
        assertEquals("COP", leida.calcularTotal().getCodigoMoneda());
        assertEquals(new Fecha(2026, 1, 1), leida.getLineas().get(0).getPeriodo().getInicio());
        assertEquals(pagador.getId(), leida.getPagador().getId());
        assertTrue(repositorioOrden.buscarPendientes().stream().anyMatch(o -> o.getId().equals(guardada.getId())));
        assertEquals(1, repositorioOrden.buscarPendientesPorPagador(pagador.getId()).size());
        assertEquals(1, repositorioOrden.buscarPorPagador(pagador.getId(),
                new Periodo(new Fecha(2026, 4, 1), new Fecha(2026, 4, 30))).size());

        leida.registrarIntento(new Pago(leida.calcularTotal(), "VISA **** 1234", "REF-PRUEBA-1", FechaHora.ahora()));
        repositorioOrden.actualizar(leida);
        entityManager.flush();
        entityManager.clear();

        OrdenCobro conIntento = repositorioOrden.buscarPorReferenciaPago("REF-PRUEBA-1").orElseThrow();
        assertEquals(EstadoPago.EN_VERIFICACION, conIntento.buscarPago("REF-PRUEBA-1").getEstado());
        conIntento.registrarResultado("REF-PRUEBA-1", EstadoPago.APROBADO, "AUT123", "00");
        conIntento.buscarPago("REF-PRUEBA-1").asignarComprobante("CP-000001");
        repositorioOrden.actualizar(conIntento);
        entityManager.flush();
        entityManager.clear();

        OrdenCobro pagada = repositorioOrden.buscarPorId(guardada.getId()).orElseThrow();
        assertEquals(EstadoOrdenCobro.PAGADA, pagada.getEstado());
        Pago pago = pagada.getPagos().get(0);
        assertEquals(new BigDecimal("150000.40"), pago.getMonto().getMonto());
        assertEquals("CP-000001", pago.getNumeroComprobante());
        assertTrue(pago.estaAprobado());
        assertTrue(repositorioOrden.buscarPorReferenciaPago("NO-EXISTE").isEmpty());
    }

    @Test
    void elSiguienteNumeroAvanzaConLasOrdenesGuardadas() {
        int anio = LocalDate.now(ZoneId.of("America/Bogota")).getYear();
        assertEquals("OC-" + anio + "-000001", repositorioOrden.siguienteNumero());
        repositorioOrden.guardar(new OrdenCobro(repositorioOrden.siguienteNumero(), clienteSemilla(),
                new Fecha(2026, 4, 1), new Fecha(2026, 4, 15), linea("1")));
        entityManager.flush();
        assertEquals("OC-" + anio + "-000002", repositorioOrden.siguienteNumero());
    }
}
