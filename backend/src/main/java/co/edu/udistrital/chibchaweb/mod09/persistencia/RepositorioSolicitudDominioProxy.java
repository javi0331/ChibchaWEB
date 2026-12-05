package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class RepositorioSolicitudDominioProxy extends RepositorioConContingencia implements RepositorioSolicitudDominio {

    private static final String ENTIDAD = "SolicitudDominio";
    private static final Set<EstadoSolicitud> ESTADOS_DE_RESPUESTA =
            Set.of(EstadoSolicitud.EN_TRAMITE, EstadoSolicitud.APROBADA, EstadoSolicitud.RECHAZADA);

    private final RepositorioSolicitudDominio repositorioReal;
    private final RepositorioCliente repositorioCliente;
    private final RepositorioSitioWeb repositorioSitioWeb;
    private final RepositorioRegistrador repositorioRegistrador;

    public RepositorioSolicitudDominioProxy(
            @Qualifier("mapeadorSolicitudDominio") RepositorioSolicitudDominio repositorioReal,
            GestorArchivoContingencia gestor,
            @Value("${chibchaweb.contingencia.timeout-segundos:5}") Integer tiempoMaximoEsperaSegundos,
            EntityManager entityManager,
            @Qualifier("mapeadorCliente") RepositorioCliente repositorioCliente,
            @Qualifier("mapeadorSitioWeb") RepositorioSitioWeb repositorioSitioWeb,
            RepositorioRegistrador repositorioRegistrador) {
        super(gestor, tiempoMaximoEsperaSegundos, entityManager);
        this.repositorioReal = repositorioReal;
        this.repositorioCliente = repositorioCliente;
        this.repositorioSitioWeb = repositorioSitioWeb;
        this.repositorioRegistrador = repositorioRegistrador;
    }

    @Override
    public String obtenerEntidad() {
        return ENTIDAD;
    }

    @Override
    public SolicitudDominio guardar(SolicitudDominio solicitud) {
        return escribir(() -> repositorioReal.guardar(solicitud), TipoOperacion.CREAR, () -> instantanea(solicitud));
    }

    @Override
    public SolicitudDominio actualizar(SolicitudDominio solicitud) {
        return escribir(() -> repositorioReal.actualizar(solicitud), TipoOperacion.ACTUALIZAR,
                () -> instantanea(solicitud));
    }

    @Override
    public Optional<SolicitudDominio> buscarPorId(Integer id) {
        return leer(() -> repositorioReal.buscarPorId(id));
    }

    @Override
    public Optional<SolicitudDominio> buscarPorIdParaActualizar(Integer id) {
        return leer(() -> repositorioReal.buscarPorIdParaActualizar(id));
    }

    @Override
    public Optional<SolicitudDominio> buscarPorNumero(String numero) {
        return leer(() -> repositorioReal.buscarPorNumero(numero));
    }

    @Override
    public Boolean existeEnCurso(String nombreDominio) {
        return leer(() -> repositorioReal.existeEnCurso(nombreDominio));
    }

    @Override
    public List<SolicitudDominio> buscarPorCriterio(CriterioBusquedaSolicitud criterio) {
        return leer(() -> repositorioReal.buscarPorCriterio(criterio));
    }

    @Override
    public String siguienteNumero() {
        return leer(repositorioReal::siguienteNumero);
    }

    @Override
    public Boolean reintegrar(RegistroContingencia registro) {
        JsonNode contenido = leerJson(registro.getContenido());
        if (registro.getTipoOperacion() == TipoOperacion.CREAR) {
            return reintegrarCreacion(contenido);
        }
        return reintegrarActualizacion(contenido);
    }

    private Boolean reintegrarCreacion(JsonNode contenido) {
        String numero = texto(contenido, "numero");
        String nombreDominio = texto(contenido, "nombreDominio");
        Optional<SolicitudDominio> conMismoNumero = repositorioReal.buscarPorNumero(numero);
        if (conMismoNumero.isPresent() && conMismoNumero.get().getNombreDominio().equals(nombreDominio)) {
            return true;
        }
        if (repositorioReal.existeEnCurso(nombreDominio)) {
            return false;
        }
        Optional<Cliente> solicitante = repositorioCliente.buscarPorId(entero(contenido, "idSolicitante"));
        Optional<SitioWeb> sitio = repositorioSitioWeb.buscarPorId(entero(contenido, "idSitioWeb"));
        Optional<Registrador> registrador = repositorioRegistrador.buscarPorId(entero(contenido, "idRegistrador"));
        if (solicitante.isEmpty() || sitio.isEmpty() || registrador.isEmpty()) {
            return false;
        }
        List<ContactoDominio> contactos = contactos(contenido);
        ContactoDominio titular = contactos.stream().filter(c -> c.getTipo() == TipoContacto.TITULAR).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("La solicitud no trae el contacto titular."));
        SolicitudDominio solicitud = new SolicitudDominio(conMismoNumero.isPresent() ? repositorioReal.siguienteNumero() : numero,
                TipoSolicitud.valueOf(texto(contenido, "tipo")), nombreDominio, entero(contenido, "periodoAnios"),
                solicitante.get(), sitio.get(), registrador.get(), titular);
        contactos.stream().filter(c -> c != titular).forEach(solicitud::agregarContacto);
        solicitud.setCodigoAutorizacionTransferencia(texto(contenido, "codigoAutorizacionTransferencia"));
        solicitud.setFechaSolicitud(fechaHora(contenido, "fechaSolicitud"));
        solicitud.verificarReglas();
        aplicarEstado(solicitud, contenido);
        repositorioReal.guardar(solicitud);
        return true;
    }

    private Boolean reintegrarActualizacion(JsonNode contenido) {
        Optional<SolicitudDominio> encontrada = repositorioReal.buscarPorIdParaActualizar(entero(contenido, "id"));
        if (encontrada.isEmpty()) {
            return false;
        }
        aplicarEstado(encontrada.get(), contenido);
        repositorioReal.actualizar(encontrada.get());
        return true;
    }

    private static void aplicarEstado(SolicitudDominio solicitud, JsonNode contenido) {
        EstadoSolicitud destino = EstadoSolicitud.valueOf(texto(contenido, "estado"));
        if (solicitud.getEstado() == EstadoSolicitud.REGISTRADA && destino != EstadoSolicitud.REGISTRADA) {
            solicitud.registrarEnvio(texto(contenido, "acuseRecibo"), fechaHora(contenido, "fechaEnvio"));
        }
        if (ESTADOS_DE_RESPUESTA.contains(destino) && solicitud.estaEnCurso() && solicitud.getEstado() != destino) {
            solicitud.registrarRespuesta(destino, texto(contenido, "codigoRespuesta"), texto(contenido, "mensajeRespuesta"),
                    fechaHora(contenido, "fechaRespuesta"));
        }
    }

    private static List<ContactoDominio> contactos(JsonNode contenido) {
        List<ContactoDominio> resultado = new ArrayList<>();
        for (JsonNode nodo : contenido.path("contactos")) {
            ContactoDominio contacto = new ContactoDominio(TipoContacto.valueOf(texto(nodo, "tipo")), texto(nodo, "nombre"),
                    texto(nodo, "correo"), texto(nodo, "telefono"), direccion(requerido(nodo, "direccion")));
            contacto.asignarOrganizacion(texto(nodo, "organizacion"));
            resultado.add(contacto);
        }
        return resultado;
    }

    private static String instantanea(SolicitudDominio solicitud) {
        ObjectNode nodo = objeto();
        nodo.put("id", solicitud.getId());
        nodo.put("numero", solicitud.getNumero());
        nodo.put("tipo", solicitud.getTipo().name());
        nodo.put("nombreDominio", solicitud.getNombreDominio());
        nodo.put("periodoAnios", solicitud.getPeriodoAnios());
        nodo.put("codigoAutorizacionTransferencia", solicitud.getCodigoAutorizacionTransferencia());
        nodo.put("estado", solicitud.getEstado().name());
        poner(nodo, "fechaSolicitud", solicitud.getFechaSolicitud());
        poner(nodo, "fechaEnvio", solicitud.getFechaEnvio());
        nodo.put("acuseRecibo", solicitud.getAcuseRecibo());
        poner(nodo, "fechaRespuesta", solicitud.getFechaRespuesta());
        nodo.put("codigoRespuesta", solicitud.getCodigoRespuesta());
        nodo.put("mensajeRespuesta", solicitud.getMensajeRespuesta());
        nodo.put("idSolicitante", solicitud.getSolicitante().getId());
        nodo.put("idSitioWeb", solicitud.getSitioWeb().getId());
        nodo.put("idRegistrador", solicitud.getRegistrador().getId());
        ArrayNode contactos = nodo.putArray("contactos");
        for (ContactoDominio contacto : solicitud.getContactos().values()) {
            ObjectNode datos = contactos.addObject();
            datos.put("tipo", contacto.getTipo().name());
            datos.put("nombre", contacto.getNombre());
            datos.put("organizacion", contacto.getOrganizacion());
            datos.put("correo", contacto.getCorreo());
            datos.put("telefono", contacto.getTelefono());
            datos.set("direccion", nodoDireccion(contacto.getDireccion()));
        }
        return nodo.toString();
    }
}
