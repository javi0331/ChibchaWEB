package co.edu.udistrital.chibchaweb.mod05.repositorio;

import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.Cliente;
import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class AdaptadorRegistradorEsb implements PasarelaRegistrador {

    private static final Logger LOG = LoggerFactory.getLogger(AdaptadorRegistradorEsb.class);

    private final String urlBus;
    private final Integer tiempoEsperaSegundos;
    private final RestClient clienteHttp;
    private final ObjectMapper objectMapper;

    public AdaptadorRegistradorEsb(@Value("${chibchaweb.esb.url}") String urlBus,
                                   @Value("${chibchaweb.esb.tiempo-espera-segundos:15}") Integer tiempoEsperaSegundos,
                                   ObjectMapper objectMapper) {
        this.urlBus = urlBus;
        this.tiempoEsperaSegundos = tiempoEsperaSegundos;
        this.objectMapper = objectMapper;
        Duration espera = Duration.ofSeconds(tiempoEsperaSegundos);
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(espera).build());
        fabrica.setReadTimeout(espera);
        this.clienteHttp = RestClient.builder().requestFactory(fabrica).build();
    }

    @Override
    public String enviar(SolicitudDominio solicitud) {
        Map<String, Object> respuesta;
        try {
            respuesta = clienteHttp.post()
                    .uri(urlBus)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(construirMensaje(solicitud))
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (peticion, res) -> {
                        throw new ExcepcionPasarelaRegistrador(explicarRechazo(solicitud, res));
                    })
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
        } catch (ResourceAccessException e) {
            throw new ExcepcionPasarelaRegistrador("El bus de servicios no responde (" + urlBus + ", espera de "
                    + tiempoEsperaSegundos + " s). La solicitud sigue registrada; inténtalo de nuevo cuando el bus esté disponible.", e);
        }
        String acuse = texto(respuesta, "acuse");
        if (acuse == null) {
            acuse = texto(respuesta, "idSolicitud");
        }
        if (acuse == null) {
            throw new ExcepcionPasarelaRegistrador("El bus de servicios no devolvió el acuse de recibo. La solicitud sigue registrada.");
        }
        String numeroRecibido = texto(respuesta, "numeroSolicitud");
        if (numeroRecibido != null && !numeroRecibido.equals(solicitud.getNumero())) {
            LOG.warn("El bus confirmó el número {} pero se envió {}", numeroRecibido, solicitud.getNumero());
        }
        LOG.info("Solicitud {} entregada por el bus: acuse={}, idSolicitud={}, estado={}, registrador={}, mensaje={}",
                solicitud.getNumero(), acuse, respuesta.get("idSolicitud"), respuesta.get("estado"),
                respuesta.get("registrador"), respuesta.get("mensaje"));
        return acuse;
    }

    private String explicarRechazo(SolicitudDominio solicitud, ClientHttpResponse respuesta) throws IOException {
        int estado = respuesta.getStatusCode().value();
        String detalle = leerError(respuesta);
        String sigueRegistrada = " La solicitud sigue registrada.";
        return switch (estado) {
            case 422 -> "El bus de servicios no tiene ruta hacia el registrador " + solicitud.getRegistrador().getNombre()
                    + " (" + detalle + ")." + sigueRegistrada
                    + " Revisa que el registrador esté configurado en el bus antes de reenviarla.";
            case 409 -> "El bus ya había recibido antes la solicitud " + solicitud.getNumero()
                    + " y no la volvió a entregar (" + detalle + ")." + sigueRegistrada
                    + " Verifica con el registrador si la entrega anterior llegó.";
            case 400 -> "El bus de servicios rechazó la solicitud por datos incompletos (" + detalle + ")." + sigueRegistrada;
            default -> estado >= 500
                    ? "El bus de servicios respondió con un error interno (HTTP " + estado + ")." + sigueRegistrada
                    + " Inténtalo más tarde."
                    : "El bus de servicios rechazó la solicitud (HTTP " + estado + ": " + detalle + ")." + sigueRegistrada;
        };
    }

    private static String texto(Map<String, Object> respuesta, String campo) {
        Object valor = respuesta == null ? null : respuesta.get(campo);
        return valor == null || valor.toString().isBlank() ? null : valor.toString();
    }

    private Map<String, Object> construirMensaje(SolicitudDominio solicitud) {
        Cliente solicitante = solicitud.getSolicitante();
        ContactoDominio titular = solicitud.obtenerContacto(TipoContacto.TITULAR).orElseThrow();

        Map<String, Object> datosTitular = new LinkedHashMap<>();
        datosTitular.put("nombres", titular.getNombre());
        datosTitular.put("documento", solicitante.getNumeroDocumento());
        datosTitular.put("correo", titular.getCorreo());
        datosTitular.put("pais", solicitante.getDireccion() == null ? null : solicitante.getDireccion().getCodigoPais());

        List<Map<String, Object>> contactos = solicitud.getContactos().values().stream()
                .filter(contacto -> contacto.getTipo() != TipoContacto.TITULAR)
                .map(contacto -> {
                    Map<String, Object> datos = new LinkedHashMap<>();
                    datos.put("tipo", contacto.getTipo().name());
                    datos.put("nombre", contacto.getNombre());
                    datos.put("correo", contacto.getCorreo());
                    datos.put("telefono", contacto.getTelefono());
                    return datos;
                })
                .toList();

        Map<String, Object> mensaje = new LinkedHashMap<>();
        mensaje.put("numero", solicitud.getNumero());
        mensaje.put("nombreDominio", solicitud.getNombreDominio());
        mensaje.put("tipoSolicitud", solicitud.getTipo().name());
        mensaje.put("periodoAnios", solicitud.getPeriodoAnios());
        mensaje.put("codigoAutorizacion", solicitud.getCodigoAutorizacionTransferencia());
        mensaje.put("registrador", solicitud.getRegistrador().getNombre());
        mensaje.put("titular", datosTitular);
        mensaje.put("contactos", contactos);
        return mensaje;
    }

    private String leerError(ClientHttpResponse respuesta) {
        try {
            JsonNode cuerpo = objectMapper.readTree(respuesta.getBody());
            if (cuerpo != null && cuerpo.hasNonNull("error")) {
                return cuerpo.get("error").asText().replaceAll("[.\\s]+$", "");
            }
        } catch (IOException ignorada) {
            LOG.debug("Respuesta de error del bus sin JSON legible", ignorada);
        }
        return "sin detalle";
    }
}
