package co.edu.udistrital.chibchaweb.mod07.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class Mod07DominioTest {

    private static final FechaHora FECHA = new FechaHora(new Fecha(2026, 12, 1), 10, 0, 0);
    private static final String DESCRIPCION = "El correo no envia mensajes desde ayer";

    private static AgenteSoporte agente(int id) {
        AgenteSoporte agente = new AgenteSoporte(TipoDocumento.CC, "100" + id, "Agente", "Numero " + id,
                "agente" + id + "@chibchaweb.co", "+573001112233", "Soporte", new Fecha(2026, 1, 5), "Correo");
        ReflectionTestUtils.setField(agente, "id", id);
        return agente;
    }

    private static Ticket ticket(Prioridad prioridad) {
        NivelBasico nivel = new NivelBasico();
        CategoriaProblema categoria = new CategoriaProblema("Correo", "Problemas de correo", prioridad, nivel);
        return new Ticket("TK-2026-000001", DESCRIPCION, mock(Cliente.class), mock(SitioWeb.class), categoria, FECHA);
    }

    private static final class RepositorioFalso implements RepositorioTicket {

        final Map<Integer, Integer> cargas = new HashMap<>();

        @Override
        public Ticket guardar(Ticket ticket) {
            return ticket;
        }

        @Override
        public Ticket actualizar(Ticket ticket) {
            return ticket;
        }

        @Override
        public java.util.Optional<Ticket> buscarPorId(Integer id) {
            return java.util.Optional.empty();
        }

        @Override
        public java.util.Optional<Ticket> buscarPorIdParaActualizar(Integer id) {
            return java.util.Optional.empty();
        }

        @Override
        public List<Ticket> buscarPorCriterio(CriterioBusquedaTicket criterio) {
            return List.of();
        }

        @Override
        public Integer contarAbiertosPorContratante(Integer idContratante) {
            return 0;
        }

        @Override
        public Integer contarAbiertosPorAgente(Integer idAgente) {
            return cargas.getOrDefault(idAgente, 0);
        }

        @Override
        public String siguienteConsecutivo() {
            return "TK-2026-000001";
        }
    }

    @Test
    void elTicketNaceAbiertoConLaPrioridadSugeridaYValidaSusDatos() {
        Ticket ticket = ticket(Prioridad.ALTA);
        assertEquals(EstadoTicket.ABIERTO, ticket.getEstado());
        assertEquals(Prioridad.ALTA, ticket.getPrioridad());
        assertTrue(ticket.estaAbierto());
        assertNull(ticket.getNivelActual());
        assertNull(ticket.getAgenteAsignado());
        CategoriaProblema categoria = ticket.getCategoria();
        assertThrows(IllegalArgumentException.class, () -> new Ticket("TK-2026-000002", "corta", mock(Cliente.class),
                mock(SitioWeb.class), categoria, FECHA));
        assertThrows(IllegalArgumentException.class, () -> new Ticket("TK-2026-000002", "x".repeat(2001),
                mock(Cliente.class), mock(SitioWeb.class), categoria, FECHA));
        assertThrows(IllegalArgumentException.class, () -> new Ticket("TK-2026-000002", DESCRIPCION, null,
                mock(SitioWeb.class), categoria, FECHA));
        assertThrows(IllegalArgumentException.class, () -> new Ticket("TK-2026-000002", DESCRIPCION,
                mock(Cliente.class), mock(SitioWeb.class), null, FECHA));
    }

    @Test
    void clasificarAsignarEscalarYCerrarSiguenElCicloDelTicket() {
        Ticket ticket = ticket(Prioridad.MEDIA);
        NivelIntermedio n2 = new NivelIntermedio();
        ticket.clasificar(n2, Prioridad.ALTA);
        assertSame(n2, ticket.getNivelActual());
        assertEquals(Prioridad.ALTA, ticket.getPrioridad());

        AgenteSoporte agente = agente(1);
        ticket.asignarAgente(agente);
        assertEquals(EstadoTicket.ASIGNADO, ticket.getEstado());

        NivelEspecializado n3 = new NivelEspecializado();
        ticket.escalar(n3, "Requiere acceso al servidor", FECHA);
        assertEquals(EstadoTicket.ESCALADO, ticket.getEstado());
        assertSame(n3, ticket.getNivelActual());
        assertNull(ticket.getAgenteAsignado());
        SeguimientoTicket escalamiento = ticket.getSeguimientos().get(0);
        assertEquals(TipoSeguimiento.ESCALAMIENTO, escalamiento.getTipo());
        assertEquals("Requiere acceso al servidor", escalamiento.getDescripcion());
        assertEquals(agente.getCorreo(), escalamiento.getRegistradoPor());
        assertSame(ticket, escalamiento.getTicket());

        ticket.agregarSeguimiento(new SeguimientoTicket(TipoSeguimiento.ACCION, "Se reinicio el servicio",
                "agente2@chibchaweb.co", FECHA));
        ticket.cerrar("Se corrigio el registro MX", FECHA);
        assertEquals(EstadoTicket.CERRADO, ticket.getEstado());
        assertFalse(ticket.estaAbierto());
        assertEquals("Se corrigio el registro MX", ticket.getSolucion());
        assertEquals(FECHA, ticket.getFechaCierre());
        assertEquals(3, ticket.getSeguimientos().size());
        assertEquals(TipoSeguimiento.CIERRE, ticket.getSeguimientos().get(2).getTipo());
        assertEquals(Ticket.REGISTRADO_POR_SISTEMA, ticket.getSeguimientos().get(2).getRegistradoPor());
    }

    @Test
    void unTicketCerradoNoAdmiteMasCambiosYElCierreExigeSolucion() {
        Ticket ticket = ticket(Prioridad.BAJA);
        assertThrows(IllegalArgumentException.class, () -> ticket.cerrar("  ", FECHA));
        assertThrows(IllegalArgumentException.class, () -> ticket.escalar(new NivelIntermedio(), "", FECHA));
        assertTrue(ticket.getSeguimientos().isEmpty());
        ticket.cerrar("Resuelto por telefono", FECHA);
        assertThrows(IllegalStateException.class, () -> ticket.cerrar("otra", FECHA));
        assertThrows(IllegalStateException.class, () -> ticket.asignarAgente(agente(1)));
        assertThrows(IllegalStateException.class, () -> ticket.escalar(new NivelIntermedio(), "motivo", FECHA));
        assertThrows(IllegalStateException.class, () -> ticket.agregarSeguimiento(
                new SeguimientoTicket(TipoSeguimiento.ACCION, "x", "a@b.co", FECHA)));
    }

    @Test
    void elSeguimientoValidaSusCampos() {
        assertThrows(IllegalArgumentException.class, () -> new SeguimientoTicket(null, "x", "a@b.co", FECHA));
        assertThrows(IllegalArgumentException.class, () -> new SeguimientoTicket(TipoSeguimiento.ACCION, " ", "a@b.co", FECHA));
        assertThrows(IllegalArgumentException.class, () -> new SeguimientoTicket(TipoSeguimiento.ACCION,
                "x".repeat(2001), "a@b.co", FECHA));
        assertThrows(IllegalArgumentException.class, () -> new SeguimientoTicket(TipoSeguimiento.ACCION, "x", null, FECHA));
        assertThrows(IllegalArgumentException.class, () -> new SeguimientoTicket(TipoSeguimiento.ACCION, "x", "a@b.co", null));
    }

    @Test
    void laCategoriaSeCreaActivaCambiaDeNivelYSeDesactiva() {
        NivelBasico n1 = new NivelBasico();
        NivelIntermedio n2 = new NivelIntermedio();
        CategoriaProblema categoria = new CategoriaProblema("DNS", "Problemas de DNS", Prioridad.ALTA, n1);
        assertTrue(categoria.getActiva());
        categoria.cambiarNivelInicial(n2);
        assertSame(n2, categoria.getNivelInicial());
        categoria.desactivar();
        assertFalse(categoria.getActiva());
        assertThrows(IllegalArgumentException.class, () -> new CategoriaProblema(" ", "d", Prioridad.BAJA, n1));
        assertThrows(IllegalArgumentException.class, () -> new CategoriaProblema("a".repeat(61), "d", Prioridad.BAJA, n1));
        assertThrows(IllegalArgumentException.class, () -> new CategoriaProblema("DNS", "d", Prioridad.BAJA, null));
    }

    @Test
    void cadaNivelDecideQuePrioridadesPuedeAtender() {
        NivelBasico n1 = new NivelBasico();
        NivelIntermedio n2 = new NivelIntermedio();
        NivelEspecializado n3 = new NivelEspecializado();
        assertEquals("N1", n1.getCodigo());
        assertEquals("N2", n2.getCodigo());
        assertEquals("N3", n3.getCodigo());
        for (Prioridad prioridad : Prioridad.values()) {
            Ticket ticket = ticket(prioridad);
            assertEquals(prioridad == Prioridad.BAJA || prioridad == Prioridad.MEDIA, n1.puedeAtender(ticket));
            assertEquals(prioridad != Prioridad.CRITICA, n2.puedeAtender(ticket));
            assertTrue(n3.puedeAtender(ticket));
        }
    }

    @Test
    void laCadenaPasaAlSiguienteNivelSiElActualNoPuedeOnoTieneAgente() {
        NivelBasico n1 = new NivelBasico();
        NivelIntermedio n2 = new NivelIntermedio();
        NivelEspecializado n3 = new NivelEspecializado();
        n1.establecerSiguiente(n2);
        n2.establecerSiguiente(n3);
        AgenteSoporte a1 = agente(1);
        AgenteSoporte a3 = agente(3);
        n1.agregarAgente(a1);
        n3.agregarAgente(a3);
        RepositorioFalso repositorio = new RepositorioFalso();

        Ticket baja = ticket(Prioridad.BAJA);
        assertSame(n1, n1.atender(baja, repositorio).orElseThrow());
        assertSame(a1, baja.getAgenteAsignado());

        Ticket alta = ticket(Prioridad.ALTA);
        assertSame(n3, n1.atender(alta, repositorio).orElseThrow());
        assertSame(a3, alta.getAgenteAsignado());

        a3.deshabilitar();
        Ticket critica = ticket(Prioridad.CRITICA);
        assertTrue(n1.atender(critica, repositorio).isEmpty());
        assertEquals(EstadoTicket.ABIERTO, critica.getEstado());
    }

    @Test
    void elNivelEligeAlAgenteConMenosTicketsYRotaEnElEmpate() {
        NivelBasico n1 = new NivelBasico();
        AgenteSoporte a1 = agente(1);
        AgenteSoporte a2 = agente(2);
        AgenteSoporte a3 = agente(3);
        n1.agregarAgente(a1);
        n1.agregarAgente(a2);
        n1.agregarAgente(a3);
        RepositorioFalso repositorio = new RepositorioFalso();
        repositorio.cargas.put(1, 2);

        Ticket primero = ticket(Prioridad.BAJA);
        n1.atender(primero, repositorio);
        assertSame(a2, primero.getAgenteAsignado());
        assertEquals(1, n1.getIndiceRotacion());
        Ticket segundo = ticket(Prioridad.BAJA);
        n1.atender(segundo, repositorio);
        assertSame(a3, segundo.getAgenteAsignado());
        assertEquals(2, n1.getIndiceRotacion());
        Ticket tercero = ticket(Prioridad.BAJA);
        n1.atender(tercero, repositorio);
        assertSame(a2, tercero.getAgenteAsignado());

        repositorio.cargas.put(1, 0);
        repositorio.cargas.put(2, 5);
        repositorio.cargas.put(3, 5);
        Ticket cuarto = ticket(Prioridad.BAJA);
        n1.atender(cuarto, repositorio);
        assertSame(a1, cuarto.getAgenteAsignado());
    }

    @Test
    void elNivelAgregaYRetiraAgentesYNoAceptaEnlazarseConSigoMismo() {
        NivelBasico n1 = new NivelBasico();
        AgenteSoporte a1 = agente(1);
        n1.agregarAgente(a1);
        assertThrows(IllegalArgumentException.class, () -> n1.agregarAgente(a1));
        assertEquals(1, n1.getAgentes().size());
        n1.retirarAgente(1);
        assertTrue(n1.getAgentes().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> n1.retirarAgente(1));
        assertThrows(IllegalArgumentException.class, () -> n1.establecerSiguiente(n1));
    }

    @Test
    void elConstructorArmaLaCadenaYDevuelveElNivelInicial() {
        NivelBasico n1 = new NivelBasico();
        NivelIntermedio n2 = new NivelIntermedio();
        NivelEspecializado n3 = new NivelEspecializado();
        n1.establecerSiguiente(n2);
        n2.establecerSiguiente(n3);
        ConstructorCadenaSoporte constructor = new ConstructorCadenaSoporte();
        assertSame(n1, constructor.armar(List.of(n3, n1, n2)));
        assertThrows(IllegalArgumentException.class, () -> constructor.armar(List.of()));
        assertThrows(IllegalStateException.class, () -> constructor.armar(List.of(new NivelBasico(), new NivelIntermedio())));
    }

    @Test
    void elCriterioEstaVacioHastaQueSeFijaUnFiltro() {
        CriterioBusquedaTicket criterio = new CriterioBusquedaTicket(0);
        assertEquals(1, criterio.getPagina());
        assertEquals(20, criterio.getTamanioPagina());
        assertTrue(criterio.estaVacio());
        criterio.setEstado(EstadoTicket.ABIERTO);
        assertFalse(criterio.estaVacio());
    }
}
