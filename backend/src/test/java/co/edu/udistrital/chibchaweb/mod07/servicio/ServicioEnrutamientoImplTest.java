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
        when(repositorioTicket.buscarPorIdParaActualizar(id)).thenReturn(Optional.of(ticket));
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

    @Test
    void asignaAlAgenteHabilitadoDelNivelDelTicket() {
        AgenteSoporte agente = agente(n1);
        Ticket ticket = radicarYAsignar(1, Prioridad.MEDIA, n1);
        assertSame(agente, ticket.getAgenteAsignado());
        assertEquals(EstadoTicket.ASIGNADO, ticket.getEstado());
        assertSame(n1, ticket.getNivelActual());
        assertTrue(ticket.getSeguimientos().isEmpty());
        verify(repositorioNivel).actualizar(n1);
        verify(repositorioNivel).listarTodosParaActualizar();
    }

    @Test
    void laRotacionRecorreLosAgentesYVuelveAlInicio() {
        AgenteSoporte a = agente(n1);
        AgenteSoporte b = agente(n1);
        AgenteSoporte c = agente(n1);
        List<AgenteSoporte> esperados = List.of(b, c, a, b, c, a, b);
        for (int i = 0; i < esperados.size(); i++) {
            Ticket ticket = radicarYAsignar(i + 1, Prioridad.BAJA, n1);
            assertSame(esperados.get(i), ticket.getAgenteAsignado(), "ticket " + (i + 1));
        }
        assertEquals(1, n1.getIndiceRotacion());
    }

    @Test
    void conCargasDistintasGanaElAgenteConMenosTicketsAbiertos() {
        AgenteSoporte a = agente(n1);
        AgenteSoporte b = agente(n1);
        abiertosPorAgente.put(a.getId(), 3);
        Ticket ticket = radicarYAsignar(1, Prioridad.BAJA, n1);
        assertSame(b, ticket.getAgenteAsignado());
    }

    @Test
    void sinAgentesHabilitadosElTicketQuedaClasificadoYEnCola() {
        AgenteSoporte deshabilitado = agente(n1);
        deshabilitado.deshabilitar();
        Ticket ticket = radicarYAsignar(1, Prioridad.MEDIA, n1);
        assertNull(ticket.getAgenteAsignado());
        assertEquals(EstadoTicket.ABIERTO, ticket.getEstado());
        assertSame(n1, ticket.getNivelActual());
        assertTrue(ticket.getSeguimientos().isEmpty());
        verify(repositorioNivel, never()).actualizar(any());
    }

    @Test
    void siElNivelNoTieneAgentesLoTomaElSiguienteYQuedaEnLaBitacora() {
        AgenteSoporte especialista = agente(n3);
        Ticket ticket = radicarYAsignar(1, Prioridad.MEDIA, n1);
        assertSame(especialista, ticket.getAgenteAsignado());
        assertSame(n3, ticket.getNivelActual());
        assertEquals(1, ticket.getSeguimientos().size());
        assertEquals(TipoSeguimiento.ESCALAMIENTO, ticket.getSeguimientos().get(0).getTipo());
        assertEquals(Ticket.REGISTRADO_POR_SISTEMA, ticket.getSeguimientos().get(0).getRegistradoPor());
        verify(repositorioNivel).actualizar(n3);
    }

    @Test
    void unTicketCriticoSaltaLosNivelesQueNoPuedenAtenderlo() {
        agente(n1);
        agente(n2);
        AgenteSoporte especialista = agente(n3);
        Ticket ticket = radicarYAsignar(1, Prioridad.CRITICA, n2);
        assertSame(especialista, ticket.getAgenteAsignado());
        assertSame(n3, ticket.getNivelActual());
    }

    @Test
    void noAsignaTicketsCerradosYaAsignadosONoClasificados() {
        agente(n1);
        Ticket sinClasificar = ticket(1, Prioridad.MEDIA, n1);
        assertThrows(IllegalStateException.class, () -> servicio.asignar(1));
        servicio.clasificar(1);
        servicio.asignar(1);
        assertThrows(IllegalStateException.class, () -> servicio.asignar(1));
        sinClasificar.cerrar("Resuelto por telefono", FechaHora.ahora());
        assertThrows(IllegalStateException.class, () -> servicio.asignar(1));
        assertThrows(NoSuchElementException.class, () -> servicio.asignar(99));
    }

    @Test
    void noAsignaSiMod02YaNoDaAlAgenteComoHabilitado() {
        agente(n1);
        when(servicioEmpleado.buscarAgente(anyInt())).thenReturn(Optional.empty());
        ticket(1, Prioridad.MEDIA, n1);
        servicio.clasificar(1);
        assertThrows(IllegalStateException.class, () -> servicio.asignar(1));
    }

    @Test
    void mueveAlAgenteDeUnNivelAOtroYLoRetiraDelAnterior() {
        AgenteSoporte agente = agente(n1);
        servicio.asignarNivelAgente(agente.getId(), n2.getId());
        assertTrue(n1.getAgentes().isEmpty());
        assertEquals(List.of(agente), n2.getAgentes());
        verify(repositorioNivel).actualizar(n1);
        verify(repositorioNivel).actualizar(n2);
        verify(repositorioNivel).listarTodosParaActualizar();
    }

    @Test
    void ubicaAlAgenteQueNoTeniaNivel() {
        AgenteSoporte sinNivel = new AgenteSoporte(TipoDocumento.CC, "7990000", "Sara", "Rojas",
                "sinnivel@chibchaweb.co", "+573001112233", "Soporte", new Fecha(2026, 3, 1), "DNS");
        ReflectionTestUtils.setField(sinNivel, "id", 900);
        when(servicioEmpleado.buscarAgente(900)).thenReturn(Optional.of(sinNivel));
        servicio.asignarNivelAgente(900, n3.getId());
        assertEquals(List.of(sinNivel), n3.getAgentes());
        verify(repositorioNivel).actualizar(n3);
        verify(repositorioNivel, never()).actualizar(n1);
    }

    @Test
    void noMueveAlAgenteAlMismoNivelNiConDatosInexistentesONulos() {
        AgenteSoporte agente = agente(n1);
        assertThrows(IllegalStateException.class, () -> servicio.asignarNivelAgente(agente.getId(), n1.getId()));
        assertThrows(NoSuchElementException.class, () -> servicio.asignarNivelAgente(agente.getId(), 99));
        assertThrows(NoSuchElementException.class, () -> servicio.asignarNivelAgente(99999, n2.getId()));
        assertThrows(IllegalArgumentException.class, () -> servicio.asignarNivelAgente(null, n2.getId()));
        assertThrows(IllegalArgumentException.class, () -> servicio.asignarNivelAgente(agente.getId(), null));
        assertEquals(List.of(agente), n1.getAgentes());
    }

    @Test
    void noUbicaEnUnNivelAUnAgenteInactivo() {
        AgenteSoporte agente = agente(n1);
        agente.inactivar();
        assertThrows(IllegalStateException.class, () -> servicio.asignarNivelAgente(agente.getId(), n2.getId()));
        assertEquals(List.of(agente), n1.getAgentes());
    }

    @Test
    void escalaAlSiguienteNivelReasignaConRotacionYDejaElMotivoEnLaBitacora() {
        AgenteSoporte origen = agente(n1);
        AgenteSoporte a = agente(n2);
        AgenteSoporte b = agente(n2);
        Ticket primero = radicarYAsignar(1, Prioridad.MEDIA, n1);
        Ticket segundo = radicarYAsignar(2, Prioridad.MEDIA, n1);
        assertSame(origen, primero.getAgenteAsignado());
        servicio.escalar(1, "Necesita un especialista", origen.getId());
        servicio.escalar(2, "Necesita un especialista", origen.getId());
        assertSame(n2, primero.getNivelActual());
        assertSame(b, primero.getAgenteAsignado());
        assertSame(a, segundo.getAgenteAsignado());
        assertEquals(EstadoTicket.ASIGNADO, primero.getEstado());
        assertEquals(1, primero.getSeguimientos().size());
        assertEquals(TipoSeguimiento.ESCALAMIENTO, primero.getSeguimientos().get(0).getTipo());
        assertEquals("Necesita un especialista", primero.getSeguimientos().get(0).getDescripcion());
        assertEquals(origen.getCorreo(), primero.getSeguimientos().get(0).getRegistradoPor());
        verify(repositorioNivel, org.mockito.Mockito.atLeastOnce()).actualizar(n2);
    }

    @Test
    void sinAgentesEnElSiguienteNivelDejaAlTicketEscaladoEnCola() {
        AgenteSoporte origen = agente(n1);
        Ticket ticket = radicarYAsignar(1, Prioridad.MEDIA, n1);
        servicio.escalar(1, "Sin especialista cerca");
        assertSame(n2, ticket.getNivelActual());
        assertNull(ticket.getAgenteAsignado());
        assertEquals(EstadoTicket.ESCALADO, ticket.getEstado());
        assertEquals(origen.getCorreo(), ticket.getSeguimientos().get(0).getRegistradoPor());
    }

    @Test
    void noEscalaDesdeElUltimoNivelNiTicketsCerradosNoClasificadosOAjenos() {
        AgenteSoporte especialista = agente(n3);
        Ticket critico = radicarYAsignar(1, Prioridad.CRITICA, n3);
        assertThrows(IllegalStateException.class, () -> servicio.escalar(1, "Ya no hay mas niveles"));
        assertTrue(critico.getSeguimientos().isEmpty());
        assertSame(especialista, critico.getAgenteAsignado());

        agente(n1);
        Ticket sinClasificar = ticket(2, Prioridad.MEDIA, n1);
        assertThrows(IllegalStateException.class, () -> servicio.escalar(2, "Aun sin clasificar"));
        assertTrue(sinClasificar.getSeguimientos().isEmpty());

        Ticket cerrado = radicarYAsignar(3, Prioridad.MEDIA, n1);
        cerrado.cerrar("Resuelto", FechaHora.ahora());
        assertThrows(IllegalStateException.class, () -> servicio.escalar(3, "Ya esta cerrado"));

        Ticket ajeno = radicarYAsignar(4, Prioridad.MEDIA, n1);
        assertThrows(IllegalStateException.class, () -> servicio.escalar(4, "Otro agente", 98765));
        assertSame(n1, ajeno.getNivelActual());
        assertThrows(NoSuchElementException.class, () -> servicio.escalar(99, "No existe"));
        assertThrows(IllegalArgumentException.class, () -> servicio.escalar(4, "  "));
        assertSame(n1, ajeno.getNivelActual());
    }
}
