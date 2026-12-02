package co.edu.udistrital.chibchaweb.mod05.integracion;

import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.externo.ServicioWebRegistrador;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AdaptadorRegistradorXml implements PasarelaRegistrador {

    private final Integer tiempoEsperaSegundos;
    private final TraductorXmlSolicitud traductor;
    private final ServicioWebRegistrador servicioWeb;

    public AdaptadorRegistradorXml(TraductorXmlSolicitud traductor, ServicioWebRegistrador servicioWeb,
                                   @Value("${chibchaweb.registrador.tiempo-espera-segundos:30}") Integer tiempoEsperaSegundos) {
        if (tiempoEsperaSegundos < 5 || tiempoEsperaSegundos > 120) {
            throw new IllegalArgumentException("El tiempo de espera debe estar entre 5 y 120 segundos.");
        }
        this.traductor = traductor;
        this.servicioWeb = servicioWeb;
        this.tiempoEsperaSegundos = tiempoEsperaSegundos;
    }

    @Override
    public String enviar(SolicitudDominio solicitud) {
        String xml = traductor.generar(solicitud);
        return servicioWeb.recibirSolicitud(xml, solicitud.getRegistrador().getReferenciaCredencial());
    }

    @Override
    public RespuestaRegistrador interpretarRespuesta(String mensaje) {
        return traductor.interpretarRespuesta(mensaje);
    }
}
