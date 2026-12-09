package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioTicket;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasescalamientoticketsapi;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorEscalamientoTicketTest extends BaseApiTickets {

    @Autowired
    private ServicioTicket servicioTicket;

    private static final String MOTIVO = "Requiere revisar la zona DNS con mayor acceso";

    private ResultActions escalar(String token, int idTicket, Object cuerpo) throws Exception {
        var peticion = post(RUTA_TICKETS + "/" + idTicket + "/escalamiento").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cuerpo));
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    private ResultActions escalar(String token, int idTicket) throws Exception {
        return escalar(token, idTicket, Map.of("motivo", MOTIVO));
    }

    private JsonNode consultar(String token, int idTicket) throws Exception {
        return leer(token, RUTA_TICKETS + "/" + idTicket);
    }

    @Test
    void elAgenteEscalaAlSiguienteNivelYElTicketQuedaConOtroAgente() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        int agenteN2 = agenteEnNivel("N2");
        JsonNode ticket = radicarDeLaura("Correo");
        int id = ticket.get("id").asInt();
        String nombreInicial = ticket.get("agenteAsignado").asText();
        escalar(tokenAgente(agenteN1), id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ASIGNADO"))
                .andExpect(jsonPath("$.nivel").value("N2"))
                .andExpect(jsonPath("$.seguimientos.length()").value(1))
                .andExpect(jsonPath("$.seguimientos[0].tipo").value("ESCALAMIENTO"))
                .andExpect(jsonPath("$.seguimientos[0].descripcion").value(MOTIVO));
        JsonNode despues = consultar(laura(), id);
        assertNotEquals(nombreInicial, despues.get("agenteAsignado").asText());
        assertEquals("N2", despues.get("nivel").asText());
        assertEquals("ASIGNADO", despues.get("estado").asText());
        assertTrue(agentesDelNivel("N2").contains(agenteN2));
    }

    @Test
    void elSeguimientoDeEscalamientoQuedaAtribuidoAlAgenteQueEscala() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        agenteEnNivel("N2");
        int id = radicarDeLaura("Correo").get("id").asInt();
        escalar(tokenAgente(agenteN1), id).andExpect(status().isOk());
        String registradoPor = servicioTicket.buscarPorId(id).orElseThrow().getSeguimientos().get(0).getRegistradoPor();
        assertEquals(correoAgente(agenteN1), registradoPor);
    }

    @Test
    void laRotacionDelSiguienteNivelRepartePorTurnos() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        agenteEnNivel("N2");
        agenteEnNivel("N2");
        int primero = radicarDeLaura("Correo").get("id").asInt();
        int segundo = radicarDeLaura("Correo").get("id").asInt();
        String token = tokenAgente(agenteN1);
        String agentePrimero = escalar(token, primero).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
        String agenteSegundo = escalar(token, segundo).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
        assertNotEquals(json.readTree(agentePrimero).get("agenteAsignado").asText(),
                json.readTree(agenteSegundo).get("agenteAsignado").asText());
    }

    @Test
    void siElSiguienteNivelNoTieneAgentesElTicketPasaAlSiguienteConDerivacionEnLaBitacora() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        agenteEnNivel("N3");
        int id = radicarDeLaura("Correo").get("id").asInt();
        escalar(tokenAgente(agenteN1), id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ASIGNADO"))
                .andExpect(jsonPath("$.nivel").value("N3"))
                .andExpect(jsonPath("$.seguimientos.length()").value(2))
                .andExpect(jsonPath("$.seguimientos[0].tipo").value("ESCALAMIENTO"))
                .andExpect(jsonPath("$.seguimientos[1].tipo").value("ESCALAMIENTO"));
    }

    @Test
    void sinNadieEnLosNivelesSuperioresElTicketQuedaEscaladoEnColaSinPerderse() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        int id = radicarDeLaura("Correo").get("id").asInt();
        escalar(tokenAgente(agenteN1), id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ESCALADO"))
                .andExpect(jsonPath("$.nivel").value("N2"))
                .andExpect(jsonPath("$.agenteAsignado").doesNotExist())
                .andExpect(jsonPath("$.seguimientos.length()").value(1));
        JsonNode guardado = consultar(laura(), id);
        assertEquals("ESCALADO", guardado.get("estado").asText());
    }

    @Test
    void elAgenteYaNoPuedeEscalarUnTicketQueDejoDeSerSuyo() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        agenteEnNivel("N2");
        int id = radicarDeLaura("Correo").get("id").asInt();
        String token = tokenAgente(agenteN1);
        escalar(token, id).andExpect(status().isOk());
        escalar(token, id).andExpect(status().isForbidden());
        assertEquals(1, consultar(laura(), id).get("seguimientos").size());
    }

    @Test
    void noSeEscalaDesdeElUltimoNivel() throws Exception {
        int agenteN3 = agenteEnNivel("N3");
        JsonNode ticket = radicarDeLaura("Sitio caído");
        assertEquals("N3", ticket.get("nivel").asText());
        escalar(tokenAgente(agenteN3), ticket.get("id").asInt())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").exists());
        JsonNode igual = consultar(laura(), ticket.get("id").asInt());
        assertEquals("N3", igual.get("nivel").asText());
        assertEquals("ASIGNADO", igual.get("estado").asText());
        assertEquals(0, igual.get("seguimientos").size());
    }

    @Test
    void soloElAgenteAsignadoPuedeEscalar() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        int otro = agenteEnNivel("N1");
        agenteEnNivel("N2");
        JsonNode ticket = radicarDeLaura("Correo");
        int id = ticket.get("id").asInt();
        String duenio = ticket.get("agenteAsignado").asText();
        String numeroPrimero = correoAgente(agenteN1).replace("agente", "").replace("@chibchaweb.co", "");
        String intruso = duenio.endsWith("Numero" + numeroPrimero) ? tokenAgente(otro) : tokenAgente(agenteN1);
        escalar(intruso, id).andExpect(status().isForbidden());
        assertEquals("N1", consultar(laura(), id).get("nivel").asText());
    }

    @Test
    void unTicketEnColaSinAgenteNoLoEscalaNingunAgente() throws Exception {
        int agente = agenteEnNivel("N1");
        deshabilitar(agente);
        int id = radicarDeLaura("Correo").get("id").asInt();
        escalar(tokenAgente(agente), id).andExpect(status().isForbidden());
    }

    @Test
    void sinSesionOSinPermisoNoSeEscala() throws Exception {
        int agente = agenteEnNivel("N1");
        agenteEnNivel("N2");
        int id = radicarDeLaura("Correo").get("id").asInt();
        escalar(null, id).andExpect(status().isUnauthorized());
        escalar("token-falso", id).andExpect(status().isUnauthorized());
        escalar(laura(), id).andExpect(status().isForbidden());
        escalar(administrador(), id).andExpect(status().isForbidden());
        escalar(entrar("sofia.rincon@chibchaweb.com", "Chibcha2026*"), id).andExpect(status().isForbidden());
        assertEquals("N1", consultar(laura(), id).get("nivel").asText());
        assertTrue(agentesDelNivel("N1").contains(agente));
    }

    @Test
    void ticketInexistenteDaNoEncontradoYElClienteAjenoNoVeElEscalado() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        agenteEnNivel("N2");
        escalar(tokenAgente(agenteN1), 999999).andExpect(status().isNotFound());
        int id = radicarDeLaura("Correo").get("id").asInt();
        escalar(tokenAgente(agenteN1), id).andExpect(status().isOk());
        registrarClienteNuevo("1099000333", "ajeno.escalamiento@correo.co");
        String ajeno = entrar("ajeno.escalamiento@correo.co", CONTRASENIA);
        mvc.perform(get(RUTA_TICKETS + "/" + id).header("Authorization", "Bearer " + ajeno))
                .andExpect(status().isNotFound());
    }

    @Test
    void validaElMotivo() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        agenteEnNivel("N2");
        int id = radicarDeLaura("Correo").get("id").asInt();
        String token = tokenAgente(agenteN1);
        escalar(token, id, Map.of()).andExpect(status().isBadRequest());
        escalar(token, id, Map.of("motivo", "   ")).andExpect(status().isBadRequest());
        escalar(token, id, Map.of("motivo", "a".repeat(2001))).andExpect(status().isBadRequest());
        assertEquals("N1", consultar(laura(), id).get("nivel").asText());
        escalar(token, id, Map.of("motivo", "a".repeat(2000))).andExpect(status().isOk());
    }

    @Test
    void elAgenteQueEscaloVeElDetalleCerradoPeroNoLoModificaYElClienteLoVe() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        int agenteN2 = agenteEnNivel("N2");
        int ajeno = agenteEnNivel("N1");
        int id = radicarDeLaura("Correo").get("id").asInt();
        int primero = servicioTicket.buscarPorId(id).orElseThrow().getAgenteAsignado().getId();
        int quienEscala = primero == agenteN1 ? agenteN1 : ajeno;
        int sinParticipar = quienEscala == agenteN1 ? ajeno : agenteN1;
        escalar(tokenAgente(quienEscala), id).andExpect(status().isOk());
        mvc.perform(post(RUTA_TICKETS + "/" + id + "/cierre").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("solucion", "Se corrigio la zona DNS del dominio")))
                        .header("Authorization", "Bearer " + tokenAgente(agenteN2)))
                .andExpect(status().isOk());
        JsonNode vistaAgente = consultar(tokenAgente(quienEscala), id);
        assertEquals("CERRADO", vistaAgente.get("estado").asText());
        assertEquals("ESCALAMIENTO", vistaAgente.get("seguimientos").get(0).get("tipo").asText());
        assertEquals("CIERRE", vistaAgente.get("seguimientos").get(1).get("tipo").asText());
        mvc.perform(post(RUTA_TICKETS + "/" + id + "/seguimientos").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("tipo", "ACCION", "descripcion", "Intento de modificar")))
                        .header("Authorization", "Bearer " + tokenAgente(quienEscala)))
                .andExpect(status().isForbidden());
        escalar(tokenAgente(quienEscala), id).andExpect(status().isForbidden());
        JsonNode vistaCliente = consultar(laura(), id);
        assertEquals(2, vistaCliente.get("seguimientos").size());
        mvc.perform(get(RUTA_TICKETS + "/" + id).header("Authorization", "Bearer " + tokenAgente(sinParticipar)))
                .andExpect(status().isNotFound());
    }
}
