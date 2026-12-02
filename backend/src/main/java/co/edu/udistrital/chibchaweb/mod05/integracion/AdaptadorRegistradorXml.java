package co.edu.udistrital.chibchaweb.mod05.integracion;

import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.externo.ServicioWebRegistrador;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class AdaptadorRegistradorXml implements PasarelaRegistrador {

    private final Integer tiempoEsperaSegundos;
    private final TraductorXmlSolicitud traductor;
    private final ServicioWebRegistrador servicioWeb;

    public AdaptadorRegistradorXml(TraductorXmlSolicitud traductor, ServicioWebRegistrador servicioWeb,
                                   @Value("${chibchaweb.registrador.tiempo-espera-segundos:30}") Integer tiempoEsperaSegundos) {
        if (tiempoEsperaSegundos == null || tiempoEsperaSegundos < 5 || tiempoEsperaSegundos > 120) {
            throw new IllegalArgumentException("El tiempo de espera debe estar entre 5 y 120 segundos.");
        }
        this.traductor = traductor;
        this.servicioWeb = servicioWeb;
        this.tiempoEsperaSegundos = tiempoEsperaSegundos;
    }

    @Override
    public String enviar(SolicitudDominio solicitud) {
        String xml = traductor.generar(solicitud);
        List<String> errores = traductor.validar(xml);
        if (!errores.isEmpty()) {
            throw new ExcepcionPasarelaRegistrador("El XML de la solicitud " + solicitud.getNumero()
                    + " no cumple el esquema y no se envió: " + String.join(" | ", errores));
        }
        String acuse = servicioWeb.recibirSolicitud(xml, solicitud.getRegistrador().getReferenciaCredencial());
        return acuse == null || acuse.isBlank() ? null : acuse;
    }

    @Override
    public RespuestaRegistrador interpretarRespuesta(String mensaje) {
        return traductor.interpretarRespuesta(mensaje);
    }
}
