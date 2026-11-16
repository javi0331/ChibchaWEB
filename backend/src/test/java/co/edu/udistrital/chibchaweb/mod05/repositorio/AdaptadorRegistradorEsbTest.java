package co.edu.udistrital.chibchaweb.mod05.repositorio;

import co.edu.udistrital.chibchaweb.mod01.dominio.catalogo.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.catalogo.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod01.dominio.sitios.Plataforma;
import co.edu.udistrital.chibchaweb.mod01.dominio.sitios.SitioWeb;
import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoSolicitud;
import co.edu.udistrital.chibchaweb.trv01.Direccion;
import co.edu.udistrital.chibchaweb.trv01.Fecha;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdaptadorRegistradorEsbTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AtomicReference<String> cuerpoRecibido = new AtomicReference<>();
    private HttpServer busFalso;
    private int estadoRespuesta;
    private String cuerpoRespuesta;

    @BeforeEach
    void iniciarBusFalso() throws IOException {
        busFalso = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        busFalso.createContext("/solicitudes-dominio", intercambio -> {
            cuerpoRecibido.set(new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = cuerpoRespuesta.getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().add("Content-Type", "application/json");
            intercambio.sendResponseHeaders(estadoRespuesta, bytes.length);
            try (OutputStream salida = intercambio.getResponseBody()) {
                salida.write(bytes);
            }
        });
        busFalso.start();
    }

    @AfterEach
    void detenerBusFalso() {
        busFalso.stop(0);
    }

    private AdaptadorRegistradorEsb adaptador() {
        return new AdaptadorRegistradorEsb(
                "http://127.0.0.1:" + busFalso.getAddress().getPort() + "/solicitudes-dominio", 5, objectMapper);
    }

    private void responder(int estado, String cuerpo) {
        this.estadoRespuesta = estado;
        this.cuerpoRespuesta = cuerpo;
    }

    private static SolicitudDominio solicitud() {
        Direccion direccion = new Direccion("Calle 11 # 10-35", "Sogamoso", "Boyacá", "152210", "CO");
        Cliente cliente = new Cliente(TipoDocumento.CC, "1052345678", "Laura Marcela", "Gómez Ruiz",
                "laura.gomez@correo.co", "+573001234567", direccion, new Fecha(2026, 9, 1));
        SitioWeb sitio = new SitioWeb("tiendalaura", Plataforma.UNIX, new PaqueteHosting("Chibcha-Oro", "Oro"),
                new PlanPago("Anual", 12), new Fecha(2026, 9, 1));
        Registrador registrador = new Registrador("DomiNet Global", "https://dominet.example", "boveda:x", ".net");
        SolicitudDominio solicitud = new SolicitudDominio("SD-2026-000073", TipoSolicitud.REGISTRO, "tiendalaura.net", 1,
                cliente, sitio, registrador, new ContactoDominio(TipoContacto.TITULAR, "Laura Marcela Gómez Ruiz", null,
                "laura.gomez@correo.co", "+573001234567", direccion));
        solicitud.agregarContacto(new ContactoDominio(TipoContacto.TECNICO, "Soporte ChibchaWEB", "ChibchaWEB",
                "soporte@chibchaweb.com", "+5787701234", direccion));
        return solicitud;
    }

    @Test
    void usaElAcuseDelBusYEnviaNumeroRegistradorYContactos() throws IOException {
        responder(202, """
                {"idSolicitud":"SOL-1","acuse":"ACK-SD-2026-000073","numeroSolicitud":"SD-2026-000073",
                 "estado":"ENVIADA","registrador":"DomiNet Global","mensaje":"Entregada"}""");

        String acuse = adaptador().enviar(solicitud());

        assertThat(acuse).isEqualTo("ACK-SD-2026-000073");
        JsonNode enviado = objectMapper.readTree(cuerpoRecibido.get());
        assertThat(enviado.get("numero").asText()).isEqualTo("SD-2026-000073");
        assertThat(enviado.get("registrador").asText()).isEqualTo("DomiNet Global");
        assertThat(enviado.get("titular").get("documento").asText()).isEqualTo("1052345678");
        assertThat(enviado.get("titular").get("pais").asText()).isEqualTo("CO");
        assertThat(enviado.get("contactos")).hasSize(1);
        assertThat(enviado.get("contactos").get(0).get("tipo").asText()).isEqualTo("TECNICO");
    }

    @Test
    void siNoLlegaAcuseUsaIdSolicitud() {
        responder(202, "{\"idSolicitud\":\"SOL-2\",\"estado\":\"ENVIADA\"}");

        assertThat(adaptador().enviar(solicitud())).isEqualTo("SOL-2");
    }

    @Test
    void registradorDesconocidoDevuelveMensajeClaro() {
        responder(422, "{\"error\":\"El bus no tiene una ruta hacia el registrador DomiNet Global\"}");

        assertThatThrownBy(() -> adaptador().enviar(solicitud()))
                .isInstanceOf(ExcepcionPasarelaRegistrador.class)
                .hasMessageContaining("no tiene ruta hacia el registrador DomiNet Global")
                .hasMessageContaining("sigue registrada");
    }

    @Test
    void numeroYaEntregadoDevuelveMensajeClaro() {
        responder(409, "{\"error\":\"La solicitud SD-2026-000073 ya fue entregada\"}");

        assertThatThrownBy(() -> adaptador().enviar(solicitud()))
                .isInstanceOf(ExcepcionPasarelaRegistrador.class)
                .hasMessageContaining("ya había recibido antes la solicitud SD-2026-000073")
                .hasMessageContaining("sigue registrada");
    }

    @Test
    void busApagadoDevuelveMensajeClaro() throws IOException {
        int puertoLibre;
        try (ServerSocket socket = new ServerSocket(0)) {
            puertoLibre = socket.getLocalPort();
        }
        AdaptadorRegistradorEsb sinBus = new AdaptadorRegistradorEsb(
                "http://127.0.0.1:" + puertoLibre + "/solicitudes-dominio", 2, objectMapper);

        assertThatThrownBy(() -> sinBus.enviar(solicitud()))
                .isInstanceOf(ExcepcionPasarelaRegistrador.class)
                .hasMessageContaining("no responde");
    }
}
