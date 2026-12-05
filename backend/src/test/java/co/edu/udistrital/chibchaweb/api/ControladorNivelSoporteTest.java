package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasnivelessoporteapi;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorNivelSoporteTest extends BaseApiTickets {

    private ResultActions asignar(String token, int idNivel, int idAgente) throws Exception {
        var peticion = put("/api/niveles-soporte/" + idNivel + "/agentes/" + idAgente);
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    @Test
    void elAdministradorUbicaAUnAgenteNuevoEnUnNivel() throws Exception {
        int agente = crearAgente();
        assertFalse(agentesDelNivel("N1").contains(agente));
        asignar(administrador(), idNivel("N1"), agente).andExpect(status().isNoContent());
        assertTrue(agentesDelNivel("N1").contains(agente));
    }

    @Test
    void elAdministradorMueveAlAgenteYLoRetiraDelNivelAnterior() throws Exception {
        int agente = agenteEnNivel("N1");
        asignar(administrador(), idNivel("N3"), agente).andExpect(status().isNoContent());
        assertFalse(agentesDelNivel("N1").contains(agente));
        assertEquals(java.util.List.of(agente), agentesDelNivel("N3"));
    }

    @Test
    void elMovimientoCambiaQuienAtiendeLosTicketsNuevos() throws Exception {
        int agente = agenteEnNivel("N1");
        asignar(administrador(), idNivel("N2"), agente).andExpect(status().isNoContent());
        JsonNode ticket = radicarDeLaura("Correo");
        assertEquals("ASIGNADO", ticket.get("estado").asText());
        assertEquals("N2", ticket.get("nivel").asText());
        assertEquals(1, ticket.get("seguimientos").size());
    }

    @Test
    void noSeMueveAlAgenteAlNivelAlQueYaPertenece() throws Exception {
        int agente = agenteEnNivel("N2");
        asignar(administrador(), idNivel("N2"), agente).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").exists());
        assertEquals(java.util.List.of(agente), agentesDelNivel("N2"));
    }

    @Test
    void agenteONivelInexistentesDanNoEncontrado() throws Exception {
        int agente = agenteEnNivel("N1");
        asignar(administrador(), idNivel("N2"), 999999).andExpect(status().isNotFound());
        asignar(administrador(), 999999, agente).andExpect(status().isNotFound());
        assertTrue(agentesDelNivel("N1").contains(agente));
    }

    @Test
    void soloQuienTienePermisoAsignaNiveles() throws Exception {
        int agente = crearAgente();
        int nivel = idNivel("N1");
        asignar(null, nivel, agente).andExpect(status().isUnauthorized());
        asignar("token-falso", nivel, agente).andExpect(status().isUnauthorized());
        asignar(laura(), nivel, agente).andExpect(status().isForbidden());
        asignar(entrar("sofia.rincon@chibchaweb.com", "Chibcha2026*"), nivel, agente)
                .andExpect(status().isForbidden());
        asignar(tokenAgente(agente), nivel, agente).andExpect(status().isForbidden());
        assertFalse(agentesDelNivel("N1").contains(agente));
    }
}
