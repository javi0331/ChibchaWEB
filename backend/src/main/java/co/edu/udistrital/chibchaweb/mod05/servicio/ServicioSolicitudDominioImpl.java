package co.edu.udistrital.chibchaweb.mod05.servicio;

import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.repositorio.CriterioBusquedaSolicitud;
import co.edu.udistrital.chibchaweb.mod05.repositorio.PasarelaRegistrador;
import co.edu.udistrital.chibchaweb.mod05.repositorio.RepositorioSolicitudDominio;
import co.edu.udistrital.chibchaweb.mod01.persistencia.ConvertidorFechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ServicioSolicitudDominioImpl implements ServicioSolicitudDominio {

    private static final String PATRON_DOMINIO = "[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?(\\.[a-z]{2,63})+";

    private final RepositorioSolicitudDominio repositorioSolicitud;
    private final ServicioSitioWeb servicioSitioWeb;
    private final PasarelaRegistrador pasarelaRegistrador;
    private final ConvertidorFechaHora convertidorFechaHora = new ConvertidorFechaHora();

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
        String codigo = solicitud.getCodigoAutorizacionTransferencia();
        boolean sinCodigo = codigo == null || codigo.isBlank();
        if (solicitud.getTipo() == TipoSolicitud.TRANSFERENCIA && sinCodigo) {
            throw new IllegalArgumentException("La transferencia requiere el código de autorización que entrega el proveedor actual.");
        }
        solicitud.setCodigoAutorizacionTransferencia(
                solicitud.getTipo() == TipoSolicitud.TRANSFERENCIA ? codigo.trim() : null);
        solicitud.setNumero(repositorioSolicitud.siguienteNumero());
        solicitud.setFechaSolicitud(ahora());
        return repositorioSolicitud.guardar(solicitud);
    }

    @Override
    public void enviar(Integer idSolicitud) {
        SolicitudDominio solicitud = repositorioSolicitud.buscarPorId(idSolicitud)
                .orElseThrow(() -> new NoSuchElementException("No existe la solicitud " + idSolicitud + "."));
        if (solicitud.getEstado() != EstadoSolicitud.REGISTRADA) {
            throw new IllegalStateException("La solicitud " + solicitud.getNumero()
                    + " ya fue enviada; su estado actual es " + solicitud.getEstado() + ".");
        }
        String acuseRecibo = pasarelaRegistrador.enviar(solicitud);
        solicitud.registrarEnvio(acuseRecibo, ahora());
        repositorioSolicitud.actualizar(solicitud);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDominio> consultar(CriterioBusquedaSolicitud criterio, Integer idDistribuidor) {
        if (idDistribuidor != null) {
            throw new UnsupportedOperationException("La consulta por cartera de distribuidor aún no está disponible.");
        }
        return repositorioSolicitud.buscarPorCriterio(criterio);
    }

    private FechaHora ahora() {
        return convertidorFechaHora.convertirAAtributo(OffsetDateTime.now(ZoneOffset.UTC));
    }
}
