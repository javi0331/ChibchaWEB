package co.edu.udistrital.chibchaweb.mod07.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioEmpleado;
import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.ConstructorCadenaSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.EstadoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelBasico;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelEspecializado;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelIntermedio;
import co.edu.udistrital.chibchaweb.mod07.dominio.Prioridad;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioNivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import co.edu.udistrital.chibchaweb.mod07.dominio.TipoSeguimiento;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ServicioEnrutamientoImplTest {

    private RepositorioTicket repositorioTicket;
    private RepositorioNivelSoporte repositorioNivel;
    private ServicioEmpleado servicioEmpleado;
    private ServicioEnrutamientoImpl servicio;
    private NivelBasico n1;
    private NivelIntermedio n2;
    private NivelEspecializado n3;
    private final Map<Integer, Integer> abiertosPorAgente = new HashMap<>();
    private int siguienteId = 100;

    @BeforeEach
    void preparar() {
        repositorioTicket = mock(RepositorioTicket.class);
        repositorioNivel = mock(RepositorioNivelSoporte.class);
        servicioEmpleado = mock(ServicioEmpleado.class);
        servicio = new ServicioEnrutamientoImpl(repositorioTicket, repositorioNivel, servicioEmpleado,
                new ConstructorCadenaSoporte());
        n3 = new NivelEspecializado();
        n2 = new NivelIntermedio();
        n1 = new NivelBasico();
        ReflectionTestUtils.setField(n1, "id", 1);
        ReflectionTestUtils.setField(n2, "id", 2);
        ReflectionTestUtils.setField(n3, "id", 3);
        n1.establecerSiguiente(n2);
        n2.establecerSiguiente(n3);
        List<co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte> niveles = List.of(n3, n1, n2);
        when(repositorioNivel.listarTodos()).thenReturn(niveles);
        when(repositorioNivel.listarTodosParaActualizar()).thenReturn(niveles);
        when(repositorioTicket.actualizar(any())).thenAnswer(i -> i.getArgument(0));
        when(repositorioTicket.contarAbiertosPorAgente(anyInt()))
                .thenAnswer(i -> abiertosPorAgente.getOrDefault(i.<Integer>getArgument(0), 0));
        when(servicioEmpleado.buscarAgente(anyInt())).thenAnswer(i -> {
            Integer id = i.getArgument(0);
            return java.util.stream.Stream.of(n1, n2, n3).flatMap(n -> n.getAgentes().stream())
                    .filter(a -> a.getId().equals(id)).findFirst();
        });
    }

    private AgenteSoporte agente(co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte nivel) {
        int id = siguienteId++;
        AgenteSoporte agente = new AgenteSoporte(TipoDocumento.CC, "7" + id + "0000", "Sara", "Rojas",
                "agente" + id + "@chibchaweb.co", "+573001112233", "Soporte", new Fecha(2026, 3, 1), "DNS");
        ReflectionTestUtils.setField(agente, "id", id);
        nivel.agregarAgente(agente);
        return agente;
    }

    private Ticket ticket(int id, Prioridad prioridad, co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte inicial) {
        CategoriaProblema categoria = new CategoriaProblema("Categoria " + id, "Descripcion de la categoria",
                prioridad, inicial);
        Ticket ticket = new Ticket("TK-2026-" + String.format("%06d", id), "El sitio presenta un problema serio",
                mock(Cliente.class), mock(SitioWeb.class), categoria, FechaHora.ahora());
        ReflectionTestUtils.setField(ticket, "id", id);
        when(repositorioTicket.buscarPorId(id)).thenReturn(Optional.of(ticket));
        return ticket;
    }

    private Ticket radicarYAsignar(int id, Prioridad prioridad, co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte inicial) {
        ticket(id, prioridad, inicial);
        servicio.clasificar(id);
        Ticket resultado = servicio.asignar(id);
        if (resultado.getAgenteAsignado() != null) {
            abiertosPorAgente.merge(resultado.getAgenteAsignado().getId(), 1, Integer::sum);
        }
        return resultado;
    }

    @Test
    void clasificaConElNivelInicialYLaPrioridadDeLaCategoria() {
        Ticket ticket = ticket(1, Prioridad.ALTA, n2);
        Ticket clasificado = servicio.clasificar(1);
        assertSame(ticket, clasificado);
        assertSame(n2, clasificado.getNivelActual());
        assertEquals(Prioridad.ALTA, clasificado.getPrioridad());
        assertEquals(EstadoTicket.ABIERTO, clasificado.getEstado());
        verify(repositorioTicket).actualizar(ticket);
    }

    @Test
    void noClasificaDosVecesNiTicketsInexistentes() {
        ticket(1, Prioridad.MEDIA, n1);
        servicio.clasificar(1);
        assertThrows(IllegalStateException.class, () -> servicio.clasificar(1));
        assertThrows(NoSuchElementException.class, () -> servicio.clasificar(99));
    }

    @Test
    void noClasificaSiElNivelInicialNoEstaEnLaCadena() {
        NivelBasico ajeno = new NivelBasico();
        ReflectionTestUtils.setField(ajeno, "id", 77);
        ticket(1, Prioridad.MEDIA, ajeno);
        assertThrows(IllegalStateException.class, () -> servicio.clasificar(1));
    }
}
