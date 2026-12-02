package co.edu.udistrital.chibchaweb.mod05.servicio;

import co.edu.udistrital.chibchaweb.mod05.dominio.CriterioBusquedaSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import java.util.List;
import java.util.Optional;

public interface ServicioSolicitudDominio {

    SolicitudDominio registrar(SolicitudDominio solicitud);

    String enviar(Integer idSolicitud);

    List<SolicitudDominio> consultar(CriterioBusquedaSolicitud criterio);

    Optional<SolicitudDominio> buscarPorId(Integer idSolicitud);
}
