package co.edu.udistrital.chibchaweb.mod05.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.CriterioBusquedaSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.RepositorioRegistrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.RepositorioSolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoSolicitud;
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

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasmod05;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@Transactional
class PersistenciaMod05Test {

    @Autowired
    private RepositorioRegistrador repositorioRegistrador;

    @Autowired
    private RepositorioSolicitudDominio repositorioSolicitud;

    @Autowired
    private RepositorioSitioWeb repositorioSitioWeb;

    @Autowired
    private RepositorioCliente repositorioCliente;

    @PersistenceContext
    private EntityManager entityManager;

    private ContactoDominio contacto(TipoContacto tipo, String nombre) {
        ContactoDominio contacto = new ContactoDominio(tipo, nombre, nombre.toLowerCase().replace(" ", ".") + "@correo.co",
                "+573001234567", new Direccion("Calle 11 # 10-35", "Sogamoso", "Boyaca", "152210", "CO"));
        contacto.asignarOrganizacion("Tienda SAS");
        return contacto;
    }

    private SolicitudDominio solicitudSemilla() {
        return repositorioSolicitud.buscarPorNumero("SD-2026-000071").orElseThrow();
    }

    @Test
    void losRegistradoresYLasSolicitudesSemillaSeCargan() {
        List<Registrador> activos = repositorioRegistrador.listarActivos();
        assertEquals(2, activos.size());
        Registrador domiNet = activos.stream().filter(r -> r.getNombre().equals("DomiNet Global")).findFirst().orElseThrow();
        assertEquals(java.util.Set.of(".com", ".net", ".org"), domiNet.getExtensionesSoportadas());
        assertEquals(3, repositorioSolicitud.buscarPorCriterio(new CriterioBusquedaSolicitud(1)).size());
        SolicitudDominio aprobada = solicitudSemilla();
        assertEquals(EstadoSolicitud.APROBADA, aprobada.getEstado());
        assertEquals("CO", aprobada.getContactos().get(TipoContacto.TITULAR).getDireccion().getCodigoPais());
    }

    @Test
    void elRegistradorSeGuardaConSusExtensionesYSeActualiza() {
        Registrador nuevo = new Registrador("Registro Caribe", "https://epp.caribe.co/solicitudes",
                "boveda:registradores/caribe", ".com.co");
        nuevo.agregarExtension(".shop");
        Registrador guardado = repositorioRegistrador.guardar(nuevo);
        entityManager.flush();
        entityManager.clear();

        Registrador leido = repositorioRegistrador.buscarPorId(guardado.getId()).orElseThrow();
        assertEquals(java.util.Set.of(".com.co", ".shop"), leido.getExtensionesSoportadas());
        assertTrue(leido.getActivo());
        leido.desactivar();
        repositorioRegistrador.actualizar(leido);
        entityManager.flush();
        entityManager.clear();

        assertFalse(repositorioRegistrador.buscarPorId(guardado.getId()).orElseThrow().getActivo());
        assertEquals(2, repositorioRegistrador.listarActivos().size());
    }

    @Test
    void laSolicitudSeGuardaConSusContactosYSeRecuperaPorIdYNumero() {
        SolicitudDominio base = solicitudSemilla();
        Cliente solicitante = base.getSolicitante();
        SitioWeb sitio = repositorioSitioWeb.buscarPorCliente(solicitante.getId()).get(0);
        Registrador registrador = base.getRegistrador();
        SolicitudDominio nueva = new SolicitudDominio(repositorioSolicitud.siguienteNumero(), TipoSolicitud.REGISTRO,
                "Tienda-Nueva.co", 3, solicitante, sitio, registrador, contacto(TipoContacto.TITULAR, "Laura Gomez"));
        nueva.agregarContacto(contacto(TipoContacto.TECNICO, "Carlos Ruiz"));
        nueva.setFechaSolicitud(FechaHora.ahora());
        SolicitudDominio guardada = repositorioSolicitud.guardar(nueva);
        entityManager.flush();
        entityManager.clear();

        SolicitudDominio porId = repositorioSolicitud.buscarPorId(guardada.getId()).orElseThrow();
        SolicitudDominio porNumero = repositorioSolicitud.buscarPorNumero(guardada.getNumero()).orElseThrow();
        assertEquals(porId.getId(), porNumero.getId());
        assertEquals("tienda-nueva.co", porId.getNombreDominio());
        assertEquals(EstadoSolicitud.REGISTRADA, porId.getEstado());
        assertEquals(2, porId.getContactos().size());
        ContactoDominio tecnico = porId.obtenerContacto(TipoContacto.TECNICO).orElseThrow();
        assertEquals("carlos.ruiz@correo.co", tecnico.getCorreo());
        assertEquals("152210", tecnico.getDireccion().getCodigoPostal());
        assertEquals("CO", tecnico.getDireccion().getCodigoPais());
        assertEquals(registrador.getId(), porId.getRegistrador().getId());
    }

    @Test
    void lasBusquedasConBloqueoPesimistaDevuelvenLaSolicitudYElCliente() {
        SolicitudDominio base = solicitudSemilla();
        Integer idCliente = base.getSolicitante().getId();
        entityManager.clear();
        assertEquals(base.getId(), repositorioSolicitud.buscarPorIdParaActualizar(base.getId()).orElseThrow().getId());
        assertTrue(repositorioSolicitud.buscarPorIdParaActualizar(999999).isEmpty());
        assertEquals(idCliente, repositorioCliente.buscarPorIdParaActualizar(idCliente).orElseThrow().getId());
        assertTrue(repositorioCliente.buscarPorIdParaActualizar(999999).isEmpty());
    }

    @Test
    void elEnvioYLaRespuestaSeActualizan() {
        SolicitudDominio nueva = nuevaSolicitud("envio-prueba.co", TipoContacto.TITULAR);
        SolicitudDominio guardada = repositorioSolicitud.guardar(nueva);
        guardada.registrarEnvio("RA-1", FechaHora.ahora());
        repositorioSolicitud.actualizar(guardada);
        entityManager.flush();
        entityManager.clear();

        SolicitudDominio leida = repositorioSolicitud.buscarPorId(guardada.getId()).orElseThrow();
        assertEquals(EstadoSolicitud.ENVIADA, leida.getEstado());
        assertEquals("RA-1", leida.getAcuseRecibo());
    }

    @Test
    void laBusquedaPorCriterioFiltraPorClienteRegistradorEstadoYPeriodo() {
        SolicitudDominio base = solicitudSemilla();
        Integer idCliente = base.getSolicitante().getId();

        CriterioBusquedaSolicitud porCliente = new CriterioBusquedaSolicitud(1);
        porCliente.agregarCliente(idCliente);
        assertEquals(3, repositorioSolicitud.buscarPorCriterio(porCliente).size());

        CriterioBusquedaSolicitud otroCliente = new CriterioBusquedaSolicitud(1);
        otroCliente.agregarCliente(idCliente + 1000);
        assertTrue(repositorioSolicitud.buscarPorCriterio(otroCliente).isEmpty());

        CriterioBusquedaSolicitud porRegistrador = new CriterioBusquedaSolicitud(1);
        porRegistrador.setIdRegistrador(base.getRegistrador().getId());
        List<SolicitudDominio> deRegistrador = repositorioSolicitud.buscarPorCriterio(porRegistrador);
        assertEquals(1, deRegistrador.size());
        assertEquals("SD-2026-000071", deRegistrador.get(0).getNumero());

        CriterioBusquedaSolicitud porEstado = new CriterioBusquedaSolicitud(1);
        porEstado.setEstado(EstadoSolicitud.EN_TRAMITE);
        assertEquals("SD-2026-000064", repositorioSolicitud.buscarPorCriterio(porEstado).get(0).getNumero());

        CriterioBusquedaSolicitud porPeriodo = new CriterioBusquedaSolicitud(1);
        porPeriodo.setPeriodo(new Periodo(new Fecha(2026, 10, 1), new Fecha(2026, 10, 31)));
        assertEquals(2, repositorioSolicitud.buscarPorCriterio(porPeriodo).size());

        CriterioBusquedaSolicitud segundaPagina = new CriterioBusquedaSolicitud(2);
        segundaPagina.setTamanioPagina(2);
        assertEquals(1, repositorioSolicitud.buscarPorCriterio(segundaPagina).size());
    }

    @Test
    void existeEnCursoYElSiguienteNumeroSeCalculan() {
        assertTrue(repositorioSolicitud.existeEnCurso("lauragomez.com"));
        assertFalse(repositorioSolicitud.existeEnCurso("mitienda.net"));
        assertFalse(repositorioSolicitud.existeEnCurso("libre.co"));
        repositorioSolicitud.guardar(nuevaSolicitud("libre.co", TipoContacto.TITULAR));
        entityManager.flush();
        assertTrue(repositorioSolicitud.existeEnCurso("LIBRE.co"));

        int anio = LocalDate.now(ZoneId.of("America/Bogota")).getYear();
        String siguiente = repositorioSolicitud.siguienteNumero();
        assertTrue(siguiente.matches("SD-" + anio + "-\\d{6}"));
    }

    private SolicitudDominio nuevaSolicitud(String dominio, TipoContacto tipoTitular) {
        SolicitudDominio base = solicitudSemilla();
        SitioWeb sitio = repositorioSitioWeb.buscarPorCliente(base.getSolicitante().getId()).get(0);
        SolicitudDominio nueva = new SolicitudDominio(repositorioSolicitud.siguienteNumero(), TipoSolicitud.REGISTRO,
                dominio, 1, base.getSolicitante(), sitio, base.getRegistrador(), contacto(tipoTitular, "Laura Gomez"));
        nueva.setFechaSolicitud(FechaHora.ahora());
        return nueva;
    }
}
