package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioTicket;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebascierreticketsapi;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorCierreTicketTest extends BaseApiTickets {

    @Autowired
    private RepositorioTicket repositorioTicket;

    private static final String SOLUCION = "Se corrigio el registro MX y se confirmo el envio con el cliente";

    private ResultActions cerrar(String token, int idTicket, Object cuerpo) throws Exception {
        var peticion = post(RUTA_TICKETS + "/" + idTicket + "/cierre").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cuerpo));
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    private ResultActions cerrar(String token, int idTicket) throws Exception {
        return cerrar(token, idTicket, Map.of("solucion", SOLUCION));
    }

    private JsonNode consultar(int idTicket) throws Exception {
        return leer(laura(), RUTA_TICKETS + "/" + idTicket);
    }

    private ResultActions escalarYSeguir(String token, int idTicket, String ruta, Object cuerpo) throws Exception {
        return mvc.perform(post(RUTA_TICKETS + "/" + idTicket + "/" + ruta).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cuerpo)).header("Authorization", "Bearer " + token));
    }

    @Test
    void elAgenteCierraElTicketConLaSolucionYQuedaEnLaBitacora() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = radicarDeLaura("Correo").get("id").asInt();
        cerrar(tokenAgente(agente), id, Map.of("solucion", "  " + SOLUCION + "  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CERRADO"))
                .andExpect(jsonPath("$.solucion").value(SOLUCION))
                .andExpect(jsonPath("$.fechaCierre").isNotEmpty())
                .andExpect(jsonPath("$.seguimientos.length()").value(1))
                .andExpect(jsonPath("$.seguimientos[0].tipo").value("CIERRE"))
                .andExpect(jsonPath("$.seguimientos[0].descripcion").value(SOLUCION));
        JsonNode vista = consultar(id);
        assertEquals("CERRADO", vista.get("estado").asText());
        assertEquals(SOLUCION, vista.get("solucion").asText());
        assertFalse(vista.get("fechaCierre").isNull());
    }

    @Test
    void cerrarLiberaLaCargaDelAgente() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = radicarDeLaura("Correo").get("id").asInt();
        assertEquals(1, repositorioTicket.contarAbiertosPorAgente(agente));
        cerrar(tokenAgente(agente), id).andExpect(status().isOk());
        assertEquals(0, repositorioTicket.contarAbiertosPorAgente(agente));
    }

    @Test
    void noSeCierraDosVeces() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = radicarDeLaura("Correo").get("id").asInt();
        String token = tokenAgente(agente);
        cerrar(token, id).andExpect(status().isOk());
        cerrar(token, id, Map.of("solucion", "Otra solucion distinta")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").exists());
        JsonNode vista = consultar(id);
        assertEquals(SOLUCION, vista.get("solucion").asText());
        assertEquals(1, vista.get("seguimientos").size());
    }

    @Test
    void unTicketCerradoNoAdmiteSeguimientosNiEscalamientos() throws Exception {
        int agente = agenteEnNivel("N1");
        agenteEnNivel("N2");
        int id = radicarDeLaura("Correo").get("id").asInt();
        String token = tokenAgente(agente);
        cerrar(token, id).andExpect(status().isOk());
        escalarYSeguir(token, id, "seguimientos", Map.of("tipo", "ACCION", "descripcion", "Nota tardia"))
                .andExpect(status().isConflict());
        escalarYSeguir(token, id, "escalamiento", Map.of("motivo", "Escalamiento tardio"))
                .andExpect(status().isConflict());
        JsonNode vista = consultar(id);
        assertEquals("CERRADO", vista.get("estado").asText());
        assertEquals("N1", vista.get("nivel").asText());
        assertEquals(1, vista.get("seguimientos").size());
    }

    @Test
    void elTicketCerradoConservaLaBitacoraCompletaParaElAgenteYElCliente() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        int agenteN2 = agenteEnNivel("N2");
        int id = radicarDeLaura("Correo").get("id").asInt();
        String tokenN1 = tokenAgente(agenteN1);
        escalarYSeguir(tokenN1, id, "seguimientos", Map.of("tipo", "ACCION", "descripcion", "Revise el DNS"))
                .andExpect(status().isCreated());
        escalarYSeguir(tokenN1, id, "seguimientos", Map.of("tipo", "COMUNICACION", "descripcion", "Llame al cliente"))
                .andExpect(status().isCreated());
        escalarYSeguir(tokenN1, id, "escalamiento", Map.of("motivo", "Requiere nivel superior")).andExpect(status().isOk());
        String tokenN2 = tokenAgente(agenteN2);
        escalarYSeguir(tokenN2, id, "seguimientos", Map.of("tipo", "ACCION", "descripcion", "Reinicie el servicio"))
                .andExpect(status().isCreated());
        cerrar(tokenN2, id).andExpect(status().isOk());

        JsonNode paraAgente = leer(tokenN2, RUTA_TICKETS + "/" + id);
        assertEquals("CERRADO", paraAgente.get("estado").asText());
        assertEquals(java.util.List.of("ACCION", "COMUNICACION", "ESCALAMIENTO", "ACCION", "CIERRE"),
                tipos(paraAgente));
        assertEquals("Revise el DNS", paraAgente.get("seguimientos").get(0).get("descripcion").asText());

        JsonNode paraCliente = consultar(id);
        assertEquals(java.util.List.of("COMUNICACION", "ESCALAMIENTO", "CIERRE"), tipos(paraCliente));
        assertEquals(SOLUCION, paraCliente.get("seguimientos").get(2).get("descripcion").asText());
    }

    private static java.util.List<String> tipos(JsonNode vista) {
        java.util.List<String> tipos = new java.util.ArrayList<>();
        vista.get("seguimientos").forEach(s -> tipos.add(s.get("tipo").asText()));
        return tipos;
    }

    @Test
    void laSolucionEsObligatoriaYAcotada() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = radicarDeLaura("Correo").get("id").asInt();
        String token = tokenAgente(agente);
        cerrar(token, id, Map.of()).andExpect(status().isBadRequest());
        cerrar(token, id, Map.of("solucion", "    ")).andExpect(status().isBadRequest());
        cerrar(token, id, Map.of("solucion", "a".repeat(2001))).andExpect(status().isBadRequest());
        JsonNode abierto = consultar(id);
        assertEquals("ASIGNADO", abierto.get("estado").asText());
        assertTrue(abierto.get("solucion").isNull());
        assertTrue(abierto.get("fechaCierre").isNull());
        cerrar(token, id, Map.of("solucion", "a".repeat(2000))).andExpect(status().isOk());
    }

    @Test
    void soloElAgenteAsignadoCierra() throws Exception {
        int agente = agenteEnNivel("N1");
        int otro = agenteEnNivel("N1");
        JsonNode ticket = radicarDeLaura("Correo");
        int id = ticket.get("id").asInt();
        String numero = correoAgente(agente).replace("agente", "").replace("@chibchaweb.co", "");
        String intruso = ticket.get("agenteAsignado").asText().endsWith("Numero" + numero)
                ? tokenAgente(otro) : tokenAgente(agente);
        cerrar(intruso, id).andExpect(status().isForbidden());
        assertEquals("ASIGNADO", consultar(id).get("estado").asText());
    }

    @Test
    void elAgenteQueEscaloYaNoPuedeCerrarElTicket() throws Exception {
        int agenteN1 = agenteEnNivel("N1");
        agenteEnNivel("N2");
        int id = radicarDeLaura("Correo").get("id").asInt();
        String token = tokenAgente(agenteN1);
        escalarYSeguir(token, id, "escalamiento", Map.of("motivo", "Requiere nivel superior")).andExpect(status().isOk());
        cerrar(token, id).andExpect(status().isForbidden());
        assertEquals("ASIGNADO", consultar(id).get("estado").asText());
    }

    @Test
    void unTicketEnColaNoLoCierraNingunAgenteYUnoInexistenteDaNoEncontrado() throws Exception {
        int agente = agenteEnNivel("N1");
        deshabilitar(agente);
        int id = radicarDeLaura("Correo").get("id").asInt();
        cerrar(tokenAgente(agente), id).andExpect(status().isForbidden());
        cerrar(tokenAgente(agente), 999999).andExpect(status().isNotFound());
    }

    @Test
    void sinSesionOSinPermisoNoSeCierra() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = radicarDeLaura("Correo").get("id").asInt();
        cerrar(null, id).andExpect(status().isUnauthorized());
        cerrar("token-falso", id).andExpect(status().isUnauthorized());
        cerrar(laura(), id).andExpect(status().isForbidden());
        cerrar(administrador(), id).andExpect(status().isForbidden());
        cerrar(entrar("sofia.rincon@chibchaweb.com", "Chibcha2026*"), id).andExpect(status().isForbidden());
        assertEquals("ASIGNADO", consultar(id).get("estado").asText());
        assertTrue(agentesDelNivel("N1").contains(agente));
    }

    @Test
    void elClienteAjenoNoVeElTicketCerrado() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = radicarDeLaura("Correo").get("id").asInt();
        cerrar(tokenAgente(agente), id).andExpect(status().isOk());
        registrarClienteNuevo("1099000555", "ajeno.cierre@correo.co");
        String ajeno = entrar("ajeno.cierre@correo.co", CONTRASENIA);
        mvc.perform(get(RUTA_TICKETS + "/" + id).header("Authorization", "Bearer " + ajeno))
                .andExpect(status().isNotFound());
        cerrar(ajeno, id).andExpect(status().isForbidden());
    }
}
