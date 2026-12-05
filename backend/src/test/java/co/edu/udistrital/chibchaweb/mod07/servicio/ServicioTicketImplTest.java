package co.edu.udistrital.chibchaweb.mod07.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.EstadoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Prioridad;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioCategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.SeguimientoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import co.edu.udistrital.chibchaweb.mod07.dominio.TipoSeguimiento;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.test.util.ReflectionTestUtils;

class ServicioTicketImplTest {

    private RepositorioTicket repositorioTicket;
    private RepositorioCategoriaProblema repositorioCategoria;
    private ServicioEnrutamiento servicioEnrutamiento;
    private ServicioTicketImpl servicio;
    private Cliente cliente;
    private SitioWeb sitio;
    private CategoriaProblema categoria;

    @BeforeEach
    void preparar() {
        repositorioTicket = mock(RepositorioTicket.class);
        repositorioCategoria = mock(RepositorioCategoriaProblema.class);
        servicioEnrutamiento = mock(ServicioEnrutamiento.class);
        servicio = new ServicioTicketImpl(repositorioTicket, repositorioCategoria, servicioEnrutamiento);
        cliente = mock(Cliente.class);
        when(cliente.estaActivo()).thenReturn(true);
        sitio = mock(SitioWeb.class);
        categoria = mock(CategoriaProblema.class);
        when(categoria.getId()).thenReturn(4);
        when(categoria.getActiva()).thenReturn(true);
        when(categoria.getPrioridadSugerida()).thenReturn(Prioridad.MEDIA);
        when(repositorioCategoria.buscarPorId(4)).thenReturn(Optional.of(categoria));
        when(repositorioTicket.siguienteConsecutivo()).thenReturn("TK-2026-000007");
        when(repositorioTicket.guardar(any())).thenAnswer(i -> i.getArgument(0));
    }

    private Ticket ticket() {
        return new Ticket("TK-PENDIENTE", "El correo no envia mensajes desde ayer", cliente, sitio, categoria,
                FechaHora.ahora());
    }

    @Test
    void registraElTicketAbiertoConConsecutivoYLoClasificaYAsignaEnOrden() {
        Ticket ticket = ticket();
        Ticket asignado = mock(Ticket.class);
        when(servicioEnrutamiento.asignar(any())).thenReturn(asignado);
        Ticket resultado = servicio.registrar(ticket);
        assertSame(asignado, resultado);
        assertEquals("TK-2026-000007", ticket.getConsecutivo());
        assertEquals(EstadoTicket.ABIERTO, ticket.getEstado());
        assertEquals(Prioridad.MEDIA, ticket.getPrioridad());
        InOrder orden = inOrder(repositorioTicket, servicioEnrutamiento);
        orden.verify(repositorioTicket).guardar(ticket);
        orden.verify(servicioEnrutamiento).clasificar(ticket.getId());
        orden.verify(servicioEnrutamiento).asignar(ticket.getId());
    }

    @Test
    void rechazaTicketNulo() {
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(null));
        verify(repositorioTicket, never()).guardar(any());
    }

    @Test
    void rechazaClienteInactivo() {
        when(cliente.estaActivo()).thenReturn(false);
        assertThrows(IllegalStateException.class, () -> servicio.registrar(ticket()));
        verify(repositorioTicket, never()).guardar(any());
    }

    @Test
    void rechazaCategoriaInexistenteOInactiva() {
        when(categoria.getActiva()).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(ticket()));
        when(repositorioCategoria.buscarPorId(4)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(ticket()));
        verify(repositorioTicket, never()).guardar(any());
        verify(servicioEnrutamiento, never()).clasificar(any());
    }

    @Test
    void elTicketExigeDescripcionDeAlMenosDiezCaracteres() {
        assertThrows(IllegalArgumentException.class,
                () -> new Ticket("TK-PENDIENTE", "corta", cliente, sitio, categoria, FechaHora.ahora()));
    }

    @Test
    void listaSoloLasCategoriasActivas() {
        when(repositorioCategoria.listarActivas()).thenReturn(List.of(categoria));
        assertEquals(List.of(categoria), servicio.listarCategorias());
    }

    @Test
    void buscaElTicketPorId() {
        Ticket ticket = ticket();
        when(repositorioTicket.buscarPorId(9)).thenReturn(Optional.of(ticket));
        assertSame(ticket, servicio.buscarPorId(9).orElseThrow());
        assertEquals(Optional.empty(), servicio.buscarPorId(10));
    }

    private AgenteSoporte agente(int id) {
        AgenteSoporte agente = new AgenteSoporte(TipoDocumento.CC, "7" + id + "0000", "Sara", "Rojas",
                "agente" + id + "@chibchaweb.co", "+573001112233", "Soporte", new Fecha(2026, 3, 1), "DNS");
        ReflectionTestUtils.setField(agente, "id", id);
        return agente;
    }

    private Ticket ticketAsignadoA(AgenteSoporte agente) {
        Ticket ticket = ticket();
        ticket.asignarAgente(agente);
        when(repositorioTicket.buscarPorIdParaActualizar(9)).thenReturn(Optional.of(ticket));
        return ticket;
    }

    private SeguimientoTicket nota(TipoSeguimiento tipo) {
        return new SeguimientoTicket(tipo, "Se reviso la configuracion del servidor", "agente5@chibchaweb.co",
                FechaHora.ahora());
    }

    @Test
    void registraElSeguimientoAlFinalDeLaBitacoraDelTicketBloqueado() {
        Ticket ticket = ticketAsignadoA(agente(5));
        servicio.registrarSeguimiento(9, nota(TipoSeguimiento.ACCION), 5);
        servicio.registrarSeguimiento(9, nota(TipoSeguimiento.COMUNICACION));
        assertEquals(2, ticket.getSeguimientos().size());
        assertEquals(TipoSeguimiento.ACCION, ticket.getSeguimientos().get(0).getTipo());
        assertSame(ticket, ticket.getSeguimientos().get(1).getTicket());
        verify(repositorioTicket, org.mockito.Mockito.times(2)).actualizar(ticket);
    }

    @Test
    void soloAceptaSeguimientosDeAccionOComunicacion() {
        Ticket ticket = ticketAsignadoA(agente(5));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarSeguimiento(9, nota(TipoSeguimiento.ESCALAMIENTO)));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.registrarSeguimiento(9, nota(TipoSeguimiento.CIERRE)));
        assertThrows(IllegalArgumentException.class, () -> servicio.registrarSeguimiento(9, null));
        assertTrue(ticket.getSeguimientos().isEmpty());
        verify(repositorioTicket, never()).actualizar(ticket);
    }

    @Test
    void unTicketCerradoNoAdmiteSeguimientos() {
        Ticket ticket = ticketAsignadoA(agente(5));
        ticket.cerrar("Resuelto", FechaHora.ahora());
        int antes = ticket.getSeguimientos().size();
        assertThrows(IllegalStateException.class, () -> servicio.registrarSeguimiento(9, nota(TipoSeguimiento.ACCION)));
        assertThrows(IllegalStateException.class, () -> servicio.registrarSeguimiento(9, nota(TipoSeguimiento.ACCION), 5));
        assertEquals(antes, ticket.getSeguimientos().size());
    }

    @Test
    void rechazaAlAgenteQueNoEsElAsignadoOSiElTicketNoTieneAgenteONoExiste() {
        Ticket ticket = ticketAsignadoA(agente(5));
        assertThrows(IllegalStateException.class,
                () -> servicio.registrarSeguimiento(9, nota(TipoSeguimiento.ACCION), 6));
        Ticket enCola = ticket();
        when(repositorioTicket.buscarPorIdParaActualizar(10)).thenReturn(Optional.of(enCola));
        assertThrows(IllegalStateException.class,
                () -> servicio.registrarSeguimiento(10, nota(TipoSeguimiento.ACCION), 5));
        assertThrows(NoSuchElementException.class,
                () -> servicio.registrarSeguimiento(99, nota(TipoSeguimiento.ACCION), 5));
        assertTrue(ticket.getSeguimientos().isEmpty());
        assertTrue(enCola.getSeguimientos().isEmpty());
    }

    @Test
    void cierraElTicketConLaSolucionLaFechaYElSeguimientoDeCierre() {
        AgenteSoporte agente = agente(5);
        Ticket ticket = ticketAsignadoA(agente);
        servicio.cerrar(9, "  Se corrigio el registro MX  ", 5);
        assertEquals(EstadoTicket.CERRADO, ticket.getEstado());
        assertEquals("Se corrigio el registro MX", ticket.getSolucion());
        assertNotNull(ticket.getFechaCierre());
        assertEquals(1, ticket.getSeguimientos().size());
        assertEquals(TipoSeguimiento.CIERRE, ticket.getSeguimientos().get(0).getTipo());
        assertEquals(agente.getCorreo(), ticket.getSeguimientos().get(0).getRegistradoPor());
        verify(repositorioTicket).actualizar(ticket);
    }

    @Test
    void cerrarExigeSolucionYNoSeCierraDosVeces() {
        Ticket ticket = ticketAsignadoA(agente(5));
        assertThrows(IllegalArgumentException.class, () -> servicio.cerrar(9, null));
        assertThrows(IllegalArgumentException.class, () -> servicio.cerrar(9, "   "));
        assertThrows(IllegalArgumentException.class, () -> servicio.cerrar(9, "a".repeat(2001)));
        assertEquals(EstadoTicket.ASIGNADO, ticket.getEstado());
        servicio.cerrar(9, "Resuelto");
        assertThrows(IllegalStateException.class, () -> servicio.cerrar(9, "Otra solucion"));
        assertThrows(IllegalStateException.class, () -> servicio.cerrar(9, "Otra solucion", 5));
        assertEquals("Resuelto", ticket.getSolucion());
        assertEquals(1, ticket.getSeguimientos().size());
    }

    @Test
    void cerrarRechazaAlAgenteAjenoAlTicketSinAgenteOInexistente() {
        Ticket ticket = ticketAsignadoA(agente(5));
        assertThrows(IllegalStateException.class, () -> servicio.cerrar(9, "Resuelto", 6));
        Ticket enCola = ticket();
        when(repositorioTicket.buscarPorIdParaActualizar(10)).thenReturn(Optional.of(enCola));
        assertThrows(IllegalStateException.class, () -> servicio.cerrar(10, "Resuelto", 5));
        assertThrows(NoSuchElementException.class, () -> servicio.cerrar(99, "Resuelto", 5));
        assertEquals(EstadoTicket.ASIGNADO, ticket.getEstado());
        assertEquals(EstadoTicket.ABIERTO, enCola.getEstado());
    }
}
