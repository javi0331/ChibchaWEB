package co.edu.udistrital.chibchaweb.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasbajaticketsapi;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class BajaClienteConTicketsTest extends BaseApiTickets {

    private static final String RUTA_PERFIL = "/api/clientes/mi-perfil";
    private static final String MENSAJE = "No puedes darte de baja mientras tengas tickets de soporte sin cerrar.";

    private int crearSitio(String token, String nombre) throws Exception {
        String cuerpo = mvc.perform(post("/api/sitios-web").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(json.writeValueAsString(Map.of("nombre", nombre, "plataforma", "UNIX",
                                "idPaquete", 2, "idPlan", 2))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("id").asInt();
    }

    private int radicarDe(String token, int idSitio) throws Exception {
        String cuerpo = radicar(token, datosTicket(idSitio, idCategoria(token, "Correo"),
                "El correo no envia mensajes desde ayer"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("id").asInt();
    }

    private void darDeBajaElSitio(String token, int idSitio) throws Exception {
        mvc.perform(delete("/api/sitios-web/" + idSitio).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void unTicketSinCerrarImpideLaBajaDelClienteYCerrarloLaPermite() throws Exception {
        int agente = agenteEnNivel("N1");
        registrarClienteNuevo("1099100001", "baja.ticket.uno@correo.co");
        String token = entrar("baja.ticket.uno@correo.co", CONTRASENIA);
        int idSitio = crearSitio(token, "sitioticketuno");
        int idTicket = radicarDe(token, idSitio);
        darDeBajaElSitio(token, idSitio);

        mvc.perform(delete(RUTA_PERFIL).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(MENSAJE));
        mvc.perform(get(RUTA_PERFIL).header("Authorization", "Bearer " + token)).andExpect(status().isOk());

        mvc.perform(post(RUTA_TICKETS + "/" + idTicket + "/cierre").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + tokenAgente(agente))
                        .content(json.writeValueAsString(Map.of("solucion", "Se restablecio el servicio de correo"))))
                .andExpect(status().isOk());

        mvc.perform(delete(RUTA_PERFIL).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    void losTicketsDeOtroClienteNoImpidenLaBaja() throws Exception {
        registrarClienteNuevo("1099100002", "baja.ticket.dos@correo.co");
        registrarClienteNuevo("1099100003", "baja.ticket.tres@correo.co");
        String conTicket = entrar("baja.ticket.dos@correo.co", CONTRASENIA);
        String sinTicket = entrar("baja.ticket.tres@correo.co", CONTRASENIA);
        radicarDe(conTicket, crearSitio(conTicket, "sitioticketdos"));

        mvc.perform(delete(RUTA_PERFIL).header("Authorization", "Bearer " + sinTicket))
                .andExpect(status().isNoContent());
        mvc.perform(get(RUTA_PERFIL).header("Authorization", "Bearer " + conTicket)).andExpect(status().isOk());
    }
}
