package co.edu.udistrital.chibchaweb.mod05.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod05.dominio.CriterioBusquedaSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.RepositorioSolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.integracion.ExcepcionPasarelaRegistrador;
import co.edu.udistrital.chibchaweb.mod05.integracion.PasarelaRegistrador;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class ServicioSolicitudDominioImpl implements ServicioSolicitudDominio {

    private static final String PATRON_DOMINIO = "[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?(\\.[a-z]{2,63})+";

    private final RepositorioSolicitudDominio repositorioSolicitud;
    private final ServicioSitioWeb servicioSitioWeb;
    private final PasarelaRegistrador pasarelaRegistrador;

    public ServicioSolicitudDominioImpl(RepositorioSolicitudDominio repositorioSolicitud,
                                        ServicioSitioWeb servicioSitioWeb,
                                        PasarelaRegistrador pasarelaRegistrador) {
        this.repositorioSolicitud = repositorioSolicitud;
        this.servicioSitioWeb = servicioSitioWeb;
        this.pasarelaRegistrador = pasarelaRegistrador;
    }

    @Override
    @Transactional
    public SolicitudDominio registrar(SolicitudDominio solicitud) {
        if (solicitud == null) {
            throw new IllegalArgumentException("La solicitud es obligatoria.");
        }
        if (solicitud.getSolicitante() == null) {
            throw new IllegalArgumentException("La solicitud requiere el cliente solicitante.");
        }
        if (solicitud.getSitioWeb() == null) {
            throw new IllegalArgumentException("La solicitud requiere el sitio web.");
        }
        if (solicitud.getRegistrador() == null) {
            throw new IllegalArgumentException("La solicitud requiere el registrador.");
        }
        solicitud.verificarReglas();
        if (!solicitud.getNombreDominio().matches(PATRON_DOMINIO)) {
            throw new IllegalArgumentException("El nombre de dominio \"" + solicitud.getNombreDominio()
                    + "\" no es válido. Usa letras minúsculas, números y guiones, sin espacios.");
        }
        if (!solicitud.getSolicitante().estaActivo()) {
            throw new IllegalStateException("El cliente solicitante no está activo.");
        }
        boolean sitioDelSolicitante = servicioSitioWeb.buscarPorCliente(solicitud.getSolicitante().getId()).stream()
                .anyMatch(sitio -> sitio.getId().equals(solicitud.getSitioWeb().getId()));
        if (!sitioDelSolicitante) {
            throw new IllegalArgumentException("El sitio web elegido no pertenece al solicitante.");
        }
        Registrador registrador = solicitud.getRegistrador();
        String extension = solicitud.obtenerExtension();
        if (!registrador.getActivo() || !registrador.soportaExtension(extension)) {
            throw new IllegalArgumentException("El registrador " + registrador.getNombre()
                    + " no maneja la extensión " + extension + ".");
        }
        if (repositorioSolicitud.existeEnCurso(solicitud.getNombreDominio())) {
            throw new IllegalStateException("El dominio " + solicitud.getNombreDominio()
                    + " ya está registrado o tiene una solicitud en curso.");
        }
        if (solicitud.getTipo() == TipoSolicitud.REGISTRO) {
            solicitud.setCodigoAutorizacionTransferencia(null);
        }
        solicitud.setNumero(repositorioSolicitud.siguienteNumero());
        solicitud.setFechaSolicitud(FechaHora.ahora());
        return repositorioSolicitud.guardar(solicitud);
    }

    @Override
    @Transactional
    public String enviar(Integer idSolicitud) {
        SolicitudDominio solicitud = repositorioSolicitud.buscarPorIdParaActualizar(idSolicitud)
                .orElseThrow(() -> new NoSuchElementException("No existe la solicitud " + idSolicitud + "."));
        if (solicitud.getEstado() != EstadoSolicitud.REGISTRADA) {
            throw new IllegalStateException("La solicitud " + solicitud.getNumero()
                    + " ya fue enviada; su estado actual es " + solicitud.getEstado() + ".");
        }
        String acuseRecibo = pasarelaRegistrador.enviar(solicitud);
        if (acuseRecibo == null || acuseRecibo.isBlank()) {
            throw new ExcepcionPasarelaRegistrador("El registrador no confirmó la recepción de la solicitud "
                    + solicitud.getNumero() + "; sigue REGISTRADA y puede reenviarse.");
        }
        solicitud.registrarEnvio(acuseRecibo, FechaHora.ahora());
        repositorioSolicitud.actualizar(solicitud);
        return acuseRecibo;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDominio> consultar(CriterioBusquedaSolicitud criterio) {
        return repositorioSolicitud.buscarPorCriterio(criterio);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SolicitudDominio> buscarPorId(Integer idSolicitud) {
        return repositorioSolicitud.buscarPorId(idSolicitud);
    }
}
