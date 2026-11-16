package co.edu.udistrital.chibchaweb.mod05.servicio;

import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.repositorio.CriterioBusquedaSolicitud;
import java.util.List;

public interface ServicioSolicitudDominio {

    SolicitudDominio registrar(SolicitudDominio solicitud);

    void enviar(Integer idSolicitud);

    List<SolicitudDominio> consultar(CriterioBusquedaSolicitud criterio, Integer idDistribuidor);
}
