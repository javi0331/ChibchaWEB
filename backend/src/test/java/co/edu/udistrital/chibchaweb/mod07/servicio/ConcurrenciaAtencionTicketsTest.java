package co.edu.udistrital.chibchaweb.mod07.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioEmpleado;
import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioNivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.SeguimientoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import co.edu.udistrital.chibchaweb.mod07.dominio.TipoSeguimiento;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasconcurrenciaatencion;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class ConcurrenciaAtencionTicketsTest {

    private static final int HILOS = 4;

    @Autowired
    private ServicioTicket servicioTicket;

    @Autowired
    private ServicioEnrutamiento servicioEnrutamiento;

    @Autowired
    private RepositorioTicket repositorioTicket;

    @Autowired
    private RepositorioNivelSoporte repositorioNivel;

    @Autowired
    private RepositorioEmpleado repositorioEmpleado;

    @Autowired
    private TransactionTemplate transaccion;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void escalamientosSimultaneosDelMismoAgenteSoloSeAplicanUnaVez() throws Exception {
        AgenteSoporte agenteN1 = agenteEnNivel("N1", "9400000");
        agenteEnNivel("N2", "9410000");
        agenteEnNivel("N2", "9420000");
        agenteEnNivel("N3", "9430000");
        int idTicket = radicarEnCorreo().getId();
        assertEquals(agenteN1.getId(), repositorioTicket.buscarPorId(idTicket).orElseThrow()
                .getAgenteAsignado().getId());

        int exitosos = 0;
        int rechazados = 0;
        for (Future<Ticket> resultado : lanzar(() -> servicioEnrutamiento.escalar(idTicket,
                "Necesita revision de un nivel superior", agenteN1.getId()))) {
            try {
                assertNotNull(resultado.get(60, TimeUnit.SECONDS));
                exitosos++;
            } catch (ExecutionException e) {
                assertEquals(IllegalStateException.class, e.getCause().getClass());
                rechazados++;
            }
        }

        Ticket ticket = repositorioTicket.buscarPorId(idTicket).orElseThrow();
        assertEquals(1, exitosos);
        assertEquals(HILOS - 1, rechazados);
        assertEquals("N2", ticket.getNivelActual().getCodigo());
        assertEquals(1, ticket.getSeguimientos().size());
        assertNotNull(ticket.getAgenteAsignado());
    }

    @Test
    void seguimientosSimultaneosSeGuardanTodosSinPerderse() throws Exception {
        AgenteSoporte agente = agenteEnNivel("N1", "9440000");
        int idTicket = radicarEnCorreo().getId();

        for (Future<Void> resultado : this.<Void>lanzar(() -> {
            servicioTicket.registrarSeguimiento(idTicket, new SeguimientoTicket(TipoSeguimiento.ACCION,
                    "Revision simultanea del servidor", agente.getCorreo(), FechaHora.ahora()), agente.getId());
            return null;
        })) {
            resultado.get(60, TimeUnit.SECONDS);
        }

        Ticket ticket = repositorioTicket.buscarPorId(idTicket).orElseThrow();
        assertEquals(HILOS, ticket.getSeguimientos().size());
    }

    @Test
    void cierresSimultaneosSoloCierranUnaVez() throws Exception {
        AgenteSoporte agente = agenteEnNivel("N1", "9450000");
        int idTicket = radicarEnCorreo().getId();

        int exitosos = 0;
        int rechazados = 0;
        for (Future<Void> resultado : this.<Void>lanzar(() -> {
            servicioTicket.cerrar(idTicket, "Se corrigio el registro MX", agente.getId());
            return null;
        })) {
            try {
                resultado.get(60, TimeUnit.SECONDS);
                exitosos++;
            } catch (ExecutionException e) {
                assertEquals(IllegalStateException.class, e.getCause().getClass());
                rechazados++;
            }
        }

        Ticket ticket = repositorioTicket.buscarPorId(idTicket).orElseThrow();
        assertEquals(1, exitosos);
        assertEquals(HILOS - 1, rechazados);
        assertEquals(1, ticket.getSeguimientos().size());
        assertEquals(TipoSeguimiento.CIERRE, ticket.getSeguimientos().get(0).getTipo());
        assertNotNull(ticket.getFechaCierre());
    }

    private <T> List<Future<T>> lanzar(Callable<T> tarea) throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(HILOS);
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<T>> resultados = new ArrayList<>();
        for (int i = 0; i < HILOS; i++) {
            resultados.add(hilos.submit(() -> {
                salida.await();
                return tarea.call();
            }));
        }
        salida.countDown();
        hilos.shutdown();
        assertEquals(true, hilos.awaitTermination(90, TimeUnit.SECONDS));
        return resultados;
    }

    private Ticket radicarEnCorreo() {
        Object[] referencias = transaccion.execute(estado -> new Object[] {
                entityManager.createQuery("select c from Cliente c order by c.id", Cliente.class)
                        .setMaxResults(1).getSingleResult(),
                entityManager.createQuery("select s from SitioWeb s order by s.id", SitioWeb.class)
                        .setMaxResults(1).getSingleResult()});
        CategoriaProblema categoria = servicioTicket.listarCategorias().stream()
                .filter(c -> c.getNombre().equals("Correo")).findFirst().orElseThrow();
        return servicioTicket.registrar(new Ticket("TK-PENDIENTE", "El correo de la tienda no envia mensajes",
                (Cliente) referencias[0], (SitioWeb) referencias[1], categoria, FechaHora.ahora()));
    }

    private AgenteSoporte agenteEnNivel(String codigoNivel, String documento) {
        return transaccion.execute(estado -> {
            NivelSoporte nivel = repositorioNivel.listarTodos().stream()
                    .filter(candidato -> candidato.getCodigo().equals(codigoNivel)).findFirst().orElseThrow();
            AgenteSoporte agente = (AgenteSoporte) repositorioEmpleado.guardar(new AgenteSoporte(
                    TipoDocumento.CC, documento, "Agente", "Atencion" + documento,
                    "atencion" + documento + "@chibchaweb.co", "+573001112233", "Soporte", new Fecha(2026, 3, 1),
                    "DNS"));
            nivel.agregarAgente(agente);
            repositorioNivel.actualizar(nivel);
            return agente;
        });
    }
}
