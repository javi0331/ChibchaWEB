package co.edu.udistrital.chibchaweb.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasticketsapi;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorTicketTest extends BaseApiTickets {

    private String nombreDelAgente(JsonNode ticket) {
        return ticket.get("agenteAsignado").asText();
    }

    @Test
    void elClienteRadicaUnTicketAbiertoYClasificadoPorSuCategoria() throws Exception {
        String token = laura();
        radicar(token, datosTicket(idSitioLaura(token), idCategoria(token, "DNS y dominios"),
                "  El dominio dejo de resolver desde esta manana  "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.consecutivo").value(matchesPattern("TK-\\d{4}-\\d{6}")))
                .andExpect(jsonPath("$.estado").value("ABIERTO"))
                .andExpect(jsonPath("$.prioridad").value("ALTA"))
                .andExpect(jsonPath("$.nivel").value("N2"))
                .andExpect(jsonPath("$.agenteAsignado").doesNotExist())
                .andExpect(jsonPath("$.descripcion").value("El dominio dejo de resolver desde esta manana"))
                .andExpect(jsonPath("$.idReportadoPor").value(idLaura(token)))
                .andExpect(jsonPath("$.categoria").value("DNS y dominios"))
                .andExpect(jsonPath("$.seguimientos.length()").value(0));
    }

    @Test
    void conAgenteHabilitadoEnElNivelElTicketQuedaAsignado() throws Exception {
        agenteEnNivel("N1");
        JsonNode ticket = radicarDeLaura("Correo");
        assertEquals("ASIGNADO", ticket.get("estado").asText());
        assertEquals("N1", ticket.get("nivel").asText());
        assertEquals("MEDIA", ticket.get("prioridad").asText());
        assertFalse(nombreDelAgente(ticket).isBlank());
    }

    @Test
    void sinAgentesHabilitadosElTicketQuedaEnColaSinPerderse() throws Exception {
        int agente = agenteEnNivel("N1");
        deshabilitar(agente);
        JsonNode ticket = radicarDeLaura("Correo");
        assertEquals("ABIERTO", ticket.get("estado").asText());
        assertEquals("N1", ticket.get("nivel").asText());
        assertTrue(ticket.get("agenteAsignado").isNull());
        String token = laura();
        mvc.perform(get(RUTA_TICKETS + "/" + ticket.get("id").asInt()).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ABIERTO"));
    }

    @Test
    void laRotacionRecorreLosAgentesDelNivelYVuelveAlInicio() throws Exception {
        agenteEnNivel("N1");
        agenteEnNivel("N1");
        agenteEnNivel("N1");
        List<String> agentes = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            agentes.add(nombreDelAgente(radicarDeLaura("Facturación y pagos")));
        }
        assertEquals(3, agentes.stream().distinct().count());
        assertEquals(agentes.subList(0, 3), agentes.subList(3, 6));
    }

    @Test
    void siElNivelNoTieneAgentesLoTomaElSiguienteYQuedaEnLaBitacora() throws Exception {
        agenteEnNivel("N3");
        JsonNode ticket = radicarDeLaura("Correo");
        assertEquals("ASIGNADO", ticket.get("estado").asText());
        assertEquals("N3", ticket.get("nivel").asText());
        assertEquals(1, ticket.get("seguimientos").size());
        assertEquals("ESCALAMIENTO", ticket.get("seguimientos").get(0).get("tipo").asText());
        assertFalse(ticket.toString().contains("@chibchaweb.co"));
    }

    @Test
    void unTicketCriticoVaDirectoAlNivelEspecializado() throws Exception {
        agenteEnNivel("N1");
        agenteEnNivel("N2");
        agenteEnNivel("N3");
        JsonNode ticket = radicarDeLaura("Sitio caído");
        assertEquals("CRITICA", ticket.get("prioridad").asText());
        assertEquals("N3", ticket.get("nivel").asText());
        assertEquals("ASIGNADO", ticket.get("estado").asText());
    }

    @Test
    void listaLasCategoriasActivasParaElFormulario() throws Exception {
        String token = laura();
        mvc.perform(get(RUTA_TICKETS + "/categorias").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[?(@.nombre == 'Sitio caído')].prioridadSugerida").value("CRITICA"));
    }

    @Test
    void sinSesionOSinPermisoNoSeRadica() throws Exception {
        String token = laura();
        Map<String, Object> cuerpo = datosTicket(idSitioLaura(token), idCategoria(token, "Correo"),
                "El correo no envia mensajes");
        radicar(null, cuerpo).andExpect(status().isUnauthorized());
        radicar("token-falso", cuerpo).andExpect(status().isUnauthorized());
        radicar(administrador(), cuerpo).andExpect(status().isForbidden());
        radicar(entrar("sofia.rincon@chibchaweb.com", "Chibcha2026*"), cuerpo).andExpect(status().isForbidden());
        mvc.perform(get(RUTA_TICKETS + "/categorias").header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDistribuidorNoPuedeRadicarSobreUnSitioFueraDeSuCartera() throws Exception {
        String token = laura();
        crearDistribuidor("900555111", "soporte.dist@andina.co");
        String distribuidor = entrar("soporte.dist@andina.co", CONTRASENIA);
        radicar(distribuidor, datosTicket(idSitioLaura(token), idCategoria(token, "Correo"),
                "El correo no envia mensajes")).andExpect(status().isBadRequest());
    }

    @Test
    void validaLosDatosDelFormulario() throws Exception {
        String token = laura();
        int sitio = idSitioLaura(token);
        int categoria = idCategoria(token, "Correo");
        radicar(token, datosTicket(sitio, categoria, "corta")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("10")));
        radicar(token, datosTicket(sitio, categoria, "          ")).andExpect(status().isBadRequest());
        radicar(token, datosTicket(sitio, categoria, "a".repeat(2001))).andExpect(status().isBadRequest());
        radicar(token, datosTicket(sitio, categoria, "a".repeat(2000))).andExpect(status().isCreated());
        radicar(token, datosTicket(sitio + 9999, categoria, "El correo no envia mensajes"))
                .andExpect(status().isBadRequest());
        radicar(token, datosTicket(sitio, categoria + 9999, "El correo no envia mensajes"))
                .andExpect(status().isBadRequest());
        Map<String, Object> sinSitio = datosTicket(sitio, categoria, "El correo no envia mensajes");
        sinSitio.remove("idSitioWeb");
        radicar(token, sinSitio).andExpect(status().isBadRequest());
        Map<String, Object> sinCategoria = datosTicket(sitio, categoria, "El correo no envia mensajes");
        sinCategoria.remove("idCategoria");
        radicar(token, sinCategoria).andExpect(status().isBadRequest());
    }

    @Test
    void noSeRadicaSobreElSitioDeOtroCliente() throws Exception {
        String token = laura();
        registrarClienteNuevo("1099000111", "otro.ticket@correo.co");
        String tokenOtro = entrar("otro.ticket@correo.co", CONTRASENIA);
        radicar(tokenOtro, datosTicket(idSitioLaura(token), idCategoria(token, "Correo"),
                "El correo no envia mensajes")).andExpect(status().isBadRequest());
    }

    @Test
    void elClienteSoloVeSusTicketsYLosAjenosDanNoEncontrado() throws Exception {
        int id = radicarDeLaura("Correo").get("id").asInt();
        registrarClienteNuevo("1099000222", "ajeno.ticket@correo.co");
        String ajeno = entrar("ajeno.ticket@correo.co", CONTRASENIA);
        String propio = laura();
        mvc.perform(get(RUTA_TICKETS + "/" + id).header("Authorization", "Bearer " + propio))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mvc.perform(get(RUTA_TICKETS + "/" + id).header("Authorization", "Bearer " + ajeno))
                .andExpect(status().isNotFound());
        mvc.perform(get(RUTA_TICKETS + "/999999").header("Authorization", "Bearer " + propio))
                .andExpect(status().isNotFound());
        mvc.perform(get(RUTA_TICKETS + "/" + id).header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isOk());
        mvc.perform(get(RUTA_TICKETS + "/" + id)).andExpect(status().isUnauthorized());
    }
}
