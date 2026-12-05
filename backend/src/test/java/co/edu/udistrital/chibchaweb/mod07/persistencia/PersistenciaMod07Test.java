package co.edu.udistrital.chibchaweb.mod07.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioEmpleado;
import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.ConstructorCadenaSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.CriterioBusquedaTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.EstadoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelBasico;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelEspecializado;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelIntermedio;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.Prioridad;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioCategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioNivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.SeguimientoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import co.edu.udistrital.chibchaweb.mod07.dominio.TipoSeguimiento;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasmod07;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@Transactional
class PersistenciaMod07Test {

    @Autowired
    private RepositorioTicket repositorioTicket;

    @Autowired
    private RepositorioNivelSoporte repositorioNivel;

    @Autowired
    private RepositorioCategoriaProblema repositorioCategoria;

    @Autowired
    private RepositorioEmpleado repositorioEmpleado;

    @PersistenceContext
    private EntityManager entityManager;

    private Cliente clienteSemilla() {
        return entityManager.createQuery("select c from Cliente c order by c.id", Cliente.class)
                .setMaxResults(1).getSingleResult();
    }

    private SitioWeb sitioSemilla() {
        return entityManager.createQuery("select s from SitioWeb s order by s.id", SitioWeb.class)
                .setMaxResults(1).getSingleResult();
    }

    private NivelSoporte nivel(String codigo) {
        return repositorioNivel.listarTodos().stream().filter(n -> n.getCodigo().equals(codigo)).findFirst().orElseThrow();
    }

    private CategoriaProblema categoria(String nombre) {
        return repositorioCategoria.listarActivas().stream().filter(c -> c.getNombre().equals(nombre)).findFirst()
                .orElseThrow();
    }

    private AgenteSoporte agenteNuevo(String documento) {
        return (AgenteSoporte) repositorioEmpleado.guardar(new AgenteSoporte(TipoDocumento.CC, documento, "Sara", "Rojas",
                "agente" + documento + "@chibchaweb.co", "+573001112233", "Soporte técnico", new Fecha(2026, 3, 1), "DNS"));
    }

    private Ticket ticketNuevo(String descripcion) {
        Ticket ticket = new Ticket(repositorioTicket.siguienteConsecutivo(), descripcion, clienteSemilla(),
                sitioSemilla(), categoria("Correo"), FechaHora.ahora());
        return repositorioTicket.guardar(ticket);
    }

    @Test
    void losNivelesYLasCategoriasSemillaSeCargan() {
        List<NivelSoporte> niveles = repositorioNivel.listarTodos();
        assertEquals(3, niveles.size());
        assertInstanceOf(NivelBasico.class, nivel("N1"));
        assertInstanceOf(NivelIntermedio.class, nivel("N2"));
        assertInstanceOf(NivelEspecializado.class, nivel("N3"));
        assertSame(nivel("N2"), nivel("N1").getSiguiente());
        assertSame(nivel("N3"), nivel("N2").getSiguiente());
        assertNull(nivel("N3").getSiguiente());
        assertSame(nivel("N1"), new ConstructorCadenaSoporte().armar(niveles));
        List<CategoriaProblema> activas = repositorioCategoria.listarActivas();
        assertEquals(6, activas.size());
        CategoriaProblema sitioCaido = categoria("Sitio caído");
        assertEquals(Prioridad.CRITICA, sitioCaido.getPrioridadSugerida());
        assertEquals("N3", sitioCaido.getNivelInicial().getCodigo());
    }

    @Test
    void laColumnaDelNivelDelAgenteVivenEnLaTablaDelAgente() {
        Number columnas = (Number) entityManager.createNativeQuery("select count(*) from information_schema.columns "
                + "where lower(table_name) = 'agente_soporte' and lower(column_name) = 'id_nivel'").getSingleResult();
        assertEquals(1, columnas.intValue());
    }

    @Test
    void laCategoriaSeGuardaSeActualizaYDejaDeListarseAlDesactivarse() {
        CategoriaProblema nueva = repositorioCategoria.guardar(new CategoriaProblema("Certificados SSL",
                "Certificado vencido o no confiable.", Prioridad.MEDIA, nivel("N2")));
        entityManager.flush();
        entityManager.clear();

        CategoriaProblema leida = repositorioCategoria.buscarPorId(nueva.getId()).orElseThrow();
        assertEquals("Certificados SSL", leida.getNombre());
        assertEquals("N2", leida.getNivelInicial().getCodigo());
        leida.cambiarNivelInicial(nivel("N1"));
        leida.desactivar();
        repositorioCategoria.actualizar(leida);
        entityManager.flush();
        entityManager.clear();

        CategoriaProblema desactivada = repositorioCategoria.buscarPorId(nueva.getId()).orElseThrow();
        assertFalse(desactivada.getActiva());
        assertEquals("N1", desactivada.getNivelInicial().getCodigo());
        assertEquals(6, repositorioCategoria.listarActivas().size());
    }

    @Test
    void elNivelGuardaSusAgentesYElIndiceDeRotacion() {
        AgenteSoporte primero = agenteNuevo("7100000001");
        AgenteSoporte segundo = agenteNuevo("7100000002");
        NivelSoporte n1 = nivel("N1");
        n1.agregarAgente(primero);
        n1.agregarAgente(segundo);
        repositorioNivel.actualizar(n1);
        entityManager.flush();
        entityManager.clear();

        NivelSoporte leido = repositorioNivel.buscarPorId(n1.getId()).orElseThrow();
        assertEquals(List.of(primero.getId(), segundo.getId()), leido.getAgentes().stream().map(AgenteSoporte::getId).toList());
        assertEquals(0, leido.getIndiceRotacion());
        leido.retirarAgente(primero.getId());
        repositorioNivel.actualizar(leido);
        entityManager.flush();
        entityManager.clear();

        NivelSoporte sinPrimero = repositorioNivel.listarTodos().stream().filter(n -> n.getCodigo().equals("N1")).findFirst()
                .orElseThrow();
        assertEquals(List.of(segundo.getId()), sinPrimero.getAgentes().stream().map(AgenteSoporte::getId).toList());
    }

    @Test
    void elNivelNuevoSeEnlazaALaCadenaSinCambiarElConstructor() {
        NivelEspecializado n3 = (NivelEspecializado) nivel("N3");
        NivelEspecializado extra = new NivelEspecializado();
        ReflectionNivel.cambiarCodigo(extra, "N4", "Extremo");
        repositorioNivel.guardar(extra);
        n3.establecerSiguiente(extra);
        repositorioNivel.actualizar(n3);
        entityManager.flush();
        entityManager.clear();

        List<NivelSoporte> niveles = repositorioNivel.listarTodos();
        assertEquals(4, niveles.size());
        NivelSoporte inicial = new ConstructorCadenaSoporte().armar(niveles);
        assertEquals("N1", inicial.getCodigo());
        assertEquals("N4", inicial.getSiguiente().getSiguiente().getSiguiente().getCodigo());
    }

    @Test
    void elTicketSeGuardaConSuBitacoraYSeRecuperaPorIdYPorCriterio() {
        AgenteSoporte agente = agenteNuevo("7100000003");
        Ticket ticket = ticketNuevo("El correo de la tienda no envia mensajes");
        ticket.clasificar(nivel("N1"), Prioridad.MEDIA);
        ticket.asignarAgente(agente);
        ticket.agregarSeguimiento(new SeguimientoTicket(TipoSeguimiento.ACCION, "Se revisaron los registros MX",
                agente.getCorreo(), FechaHora.ahora()));
        ticket.escalar(nivel("N2"), "Requiere cambios en el servidor DNS", FechaHora.ahora());
        entityManager.flush();
        entityManager.clear();

        Ticket leido = repositorioTicket.buscarPorId(ticket.getId()).orElseThrow();
        assertEquals(ticket.getConsecutivo(), leido.getConsecutivo());
        assertEquals(EstadoTicket.ESCALADO, leido.getEstado());
        assertEquals("N2", leido.getNivelActual().getCodigo());
        assertNull(leido.getAgenteAsignado());
        assertEquals(Prioridad.MEDIA, leido.getPrioridad());
        assertEquals("Correo", leido.getCategoria().getNombre());
        assertEquals(2, leido.getSeguimientos().size());
        assertEquals(TipoSeguimiento.ACCION, leido.getSeguimientos().get(0).getTipo());
        assertEquals(TipoSeguimiento.ESCALAMIENTO, leido.getSeguimientos().get(1).getTipo());
        assertEquals(agente.getCorreo(), leido.getSeguimientos().get(1).getRegistradoPor());

        leido.cerrar("Se corrigio la zona DNS", FechaHora.ahora());
        repositorioTicket.actualizar(leido);
        entityManager.flush();
        entityManager.clear();

        Ticket cerrado = repositorioTicket.buscarPorId(ticket.getId()).orElseThrow();
        assertEquals(EstadoTicket.CERRADO, cerrado.getEstado());
        assertEquals("Se corrigio la zona DNS", cerrado.getSolucion());
        assertEquals(3, cerrado.getSeguimientos().size());
        assertTrue(repositorioTicket.buscarPorId(-1).isEmpty());
    }

    @Test
    void elSiguienteConsecutivoAvanzaYLosContadoresIgnoranLosCerrados() {
        int anio = LocalDate.now(ZoneId.of("America/Bogota")).getYear();
        assertEquals("TK-" + anio + "-000001", repositorioTicket.siguienteConsecutivo());
        AgenteSoporte agente = agenteNuevo("7100000004");
        Ticket primero = ticketNuevo("El sitio no carga las imagenes");
        Ticket segundo = ticketNuevo("No puedo entrar al panel de control");
        entityManager.flush();
        assertEquals("TK-" + anio + "-000003", repositorioTicket.siguienteConsecutivo());

        Integer idCliente = primero.getReportadoPor().getId();
        assertEquals(2, repositorioTicket.contarAbiertosPorContratante(idCliente));
        assertEquals(0, repositorioTicket.contarAbiertosPorAgente(agente.getId()));
        primero.asignarAgente(agente);
        segundo.asignarAgente(agente);
        entityManager.flush();
        assertEquals(2, repositorioTicket.contarAbiertosPorAgente(agente.getId()));
        segundo.cerrar("Resuelto por telefono", FechaHora.ahora());
        entityManager.flush();
        assertEquals(1, repositorioTicket.contarAbiertosPorAgente(agente.getId()));
        assertEquals(1, repositorioTicket.contarAbiertosPorContratante(idCliente));
    }

    @Test
    void laConsultaCombinaFiltrosYIncluyeTicketsSinNivelNiAgente() {
        AgenteSoporte agente = agenteNuevo("7100000005");
        Ticket sinNivel = ticketNuevo("Pregunta sobre la factura del mes");
        Ticket conNivel = ticketNuevo("El dominio no resuelve desde ayer");
        conNivel.clasificar(nivel("N2"), Prioridad.ALTA);
        conNivel.asignarAgente(agente);
        entityManager.flush();
        entityManager.clear();

        assertEquals(2, repositorioTicket.buscarPorCriterio(new CriterioBusquedaTicket(1)).size());
        CriterioBusquedaTicket porNivel = new CriterioBusquedaTicket(1);
        porNivel.setCodigoNivel("N2");
        assertEquals(List.of(conNivel.getId()),
                repositorioTicket.buscarPorCriterio(porNivel).stream().map(Ticket::getId).toList());
        CriterioBusquedaTicket porAgente = new CriterioBusquedaTicket(1);
        porAgente.setIdAgente(agente.getId());
        porAgente.setEstado(EstadoTicket.ASIGNADO);
        assertEquals(1, repositorioTicket.buscarPorCriterio(porAgente).size());
        CriterioBusquedaTicket porConsecutivo = new CriterioBusquedaTicket(1);
        porConsecutivo.setConsecutivo(sinNivel.getConsecutivo());
        porConsecutivo.setIdContratante(sinNivel.getReportadoPor().getId());
        assertEquals(List.of(sinNivel.getId()),
                repositorioTicket.buscarPorCriterio(porConsecutivo).stream().map(Ticket::getId).toList());
        CriterioBusquedaTicket porPeriodo = new CriterioBusquedaTicket(1);
        Fecha hoy = FechaHora.ahora().getFecha();
        porPeriodo.setPeriodo(new Periodo(hoy, hoy));
        assertEquals(2, repositorioTicket.buscarPorCriterio(porPeriodo).size());
        porPeriodo.setPeriodo(new Periodo(new Fecha(2020, 1, 1), new Fecha(2020, 1, 31)));
        assertTrue(repositorioTicket.buscarPorCriterio(porPeriodo).isEmpty());
        CriterioBusquedaTicket paginado = new CriterioBusquedaTicket(2);
        paginado.setTamanioPagina(1);
        assertEquals(1, repositorioTicket.buscarPorCriterio(paginado).size());
    }
}
