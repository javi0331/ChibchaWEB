package co.edu.udistrital.chibchaweb.mod05.integracion;

import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;

public interface PasarelaRegistrador {

    String enviar(SolicitudDominio solicitud);

    RespuestaRegistrador interpretarRespuesta(String mensaje);
}
