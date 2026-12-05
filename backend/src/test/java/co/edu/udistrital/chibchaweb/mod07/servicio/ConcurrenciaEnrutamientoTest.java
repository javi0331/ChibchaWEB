package co.edu.udistrital.chibchaweb.mod07.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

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
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasconcurrenciasoporte;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class ConcurrenciaEnrutamientoTest {

    private static final int AGENTES = 3;
    private static final int TICKETS_POR_AGENTE = 2;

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
    void asignacionesSimultaneasNoRepitenAgenteNiTicketYReparteParejo() throws Exception {
        List<Integer> idsTickets = radicarSinAgentes(AGENTES * TICKETS_POR_AGENTE);
        List<Integer> idsAgentes = agregarAgentesAlNivelBasico();

        ExecutorService hilos = Executors.newFixedThreadPool(idsTickets.size());
        CountDownLatch salida = new CountDownLatch(1);
        List<Future<Ticket>> resultados = new ArrayList<>();
        for (Integer idTicket : idsTickets) {
            resultados.add(hilos.submit(() -> {
                salida.await();
                return servicioEnrutamiento.asignar(idTicket);
            }));
        }
        salida.countDown();
        for (Future<Ticket> resultado : resultados) {
            assertNotNull(resultado.get(60, TimeUnit.SECONDS).getAgenteAsignado());
        }
        hilos.shutdown();
        assertEquals(true, hilos.awaitTermination(10, TimeUnit.SECONDS));

        for (Integer idAgente : idsAgentes) {
            assertEquals(TICKETS_POR_AGENTE, repositorioTicket.contarAbiertosPorAgente(idAgente));
        }
        for (Integer idTicket : idsTickets) {
            assertNotNull(repositorioTicket.buscarPorId(idTicket).orElseThrow().getAgenteAsignado());
        }
    }

    private List<Integer> radicarSinAgentes(int cantidad) {
        Object[] referencias = transaccion.execute(estado -> new Object[] {
                entityManager.createQuery("select c from Cliente c order by c.id", Cliente.class)
                        .setMaxResults(1).getSingleResult(),
                entityManager.createQuery("select s from SitioWeb s order by s.id", SitioWeb.class)
                        .setMaxResults(1).getSingleResult()});
        Cliente cliente = (Cliente) referencias[0];
        SitioWeb sitio = (SitioWeb) referencias[1];
        CategoriaProblema categoria = servicioTicket.listarCategorias().stream()
                .filter(c -> c.getNombre().equals("Correo")).findFirst().orElseThrow();
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < cantidad; i++) {
            Ticket ticket = servicioTicket.registrar(new Ticket("TK-PENDIENTE",
                    "El correo de la tienda no envia mensajes " + i, cliente, sitio, categoria, FechaHora.ahora()));
            assertNull(ticket.getAgenteAsignado());
            ids.add(ticket.getId());
        }
        return ids;
    }

    private List<Integer> agregarAgentesAlNivelBasico() {
        return transaccion.execute(estado -> {
            NivelSoporte n1 = repositorioNivel.listarTodos().stream()
                    .filter(nivel -> nivel.getCodigo().equals("N1")).findFirst().orElseThrow();
            List<Integer> ids = new ArrayList<>();
            for (int i = 0; i < AGENTES; i++) {
                AgenteSoporte agente = (AgenteSoporte) repositorioEmpleado.guardar(new AgenteSoporte(
                        TipoDocumento.CC, "930000000" + i, "Agente", "Concurrente" + i,
                        "concurrente" + i + "@chibchaweb.co", "+573001112233", "Soporte", new Fecha(2026, 3, 1), "DNS"));
                n1.agregarAgente(agente);
                ids.add(agente.getId());
            }
            repositorioNivel.actualizar(n1);
            return ids;
        });
    }
}
