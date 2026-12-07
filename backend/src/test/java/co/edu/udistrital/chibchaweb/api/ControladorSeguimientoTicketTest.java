package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod07.servicio.ServicioTicket;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasseguimientoticketsapi;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorSeguimientoTicketTest extends BaseApiTickets {

    @Autowired
    private ServicioTicket servicioTicket;

    private ResultActions seguimiento(String token, int idTicket, Object cuerpo) throws Exception {
        var peticion = post(RUTA_TICKETS + "/" + idTicket + "/seguimientos").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cuerpo));
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    private Map<String, Object> datos(String tipo, String descripcion) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        if (tipo != null) {
            cuerpo.put("tipo", tipo);
        }
        if (descripcion != null) {
            cuerpo.put("descripcion", descripcion);
        }
        return cuerpo;
    }

    private int ticketAsignado(int agente) throws Exception {
        return radicarDeLaura("Correo").get("id").asInt();
    }

    @Test
    void elAgenteAsignadoRegistraAccionesYComunicacionesEnOrden() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = ticketAsignado(agente);
        String token = tokenAgente(agente);
        seguimiento(token, id, datos("ACCION", "  Se reviso la zona DNS del dominio  "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seguimientos.length()").value(1))
                .andExpect(jsonPath("$.seguimientos[0].tipo").value("ACCION"))
                .andExpect(jsonPath("$.seguimientos[0].descripcion").value("Se reviso la zona DNS del dominio"));
        seguimiento(token, id, datos("COMUNICACION", "Se aviso al cliente por telefono"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seguimientos.length()").value(2))
                .andExpect(jsonPath("$.seguimientos[1].tipo").value("COMUNICACION"));
        JsonNode vista = leer(laura(), RUTA_TICKETS + "/" + id);
        assertEquals("ASIGNADO", vista.get("estado").asText());
        assertEquals(1, vista.get("seguimientos").size());
        assertEquals("COMUNICACION", vista.get("seguimientos").get(0).get("tipo").asText());
        assertEquals(correoAgente(agente), servicioTicket.buscarPorId(id).orElseThrow().getSeguimientos().get(0)
                .getRegistradoPor());
    }

    @Test
    void noSeRegistranSeguimientosDeEscalamientoNiCierreADedo() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = ticketAsignado(agente);
        String token = tokenAgente(agente);
        seguimiento(token, id, datos("ESCALAMIENTO", "Me lo salto")).andExpect(status().isBadRequest());
        seguimiento(token, id, datos("CIERRE", "Cerrado sin cerrar")).andExpect(status().isBadRequest());
        seguimiento(token, id, datos("NOTA", "Tipo que no existe")).andExpect(status().isBadRequest());
        assertEquals(0, leer(laura(), RUTA_TICKETS + "/" + id).get("seguimientos").size());
    }

    @Test
    void validaElTipoYLaDescripcion() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = ticketAsignado(agente);
        String token = tokenAgente(agente);
        seguimiento(token, id, datos(null, "Sin tipo")).andExpect(status().isBadRequest());
        seguimiento(token, id, datos("ACCION", null)).andExpect(status().isBadRequest());
        seguimiento(token, id, datos("ACCION", "    ")).andExpect(status().isBadRequest());
        seguimiento(token, id, datos("ACCION", "a".repeat(2001))).andExpect(status().isBadRequest());
        seguimiento(token, id, datos("ACCION", "a".repeat(2000))).andExpect(status().isCreated());
    }

    @Test
    void soloElAgenteAsignadoRegistraSeguimientos() throws Exception {
        int agente = agenteEnNivel("N1");
        int otro = agenteEnNivel("N1");
        JsonNode ticket = radicarDeLaura("Correo");
        int id = ticket.get("id").asInt();
        String numero = correoAgente(agente).replace("agente", "").replace("@chibchaweb.co", "");
        String intruso = ticket.get("agenteAsignado").asText().endsWith("Numero" + numero)
                ? tokenAgente(otro) : tokenAgente(agente);
        seguimiento(intruso, id, datos("ACCION", "Intento ajeno")).andExpect(status().isForbidden());
        assertEquals(0, leer(laura(), RUTA_TICKETS + "/" + id).get("seguimientos").size());
    }

    @Test
    void unTicketEnColaSinAgenteNoRecibeSeguimientosDeNadie() throws Exception {
        int agente = agenteEnNivel("N1");
        deshabilitar(agente);
        int id = radicarDeLaura("Correo").get("id").asInt();
        seguimiento(tokenAgente(agente), id, datos("ACCION", "Nadie lo tiene")).andExpect(status().isForbidden());
    }

    @Test
    void ticketInexistenteDaNoEncontrado() throws Exception {
        int agente = agenteEnNivel("N1");
        seguimiento(tokenAgente(agente), 999999, datos("ACCION", "No existe")).andExpect(status().isNotFound());
    }

    @Test
    void sinSesionOSinPermisoNoSeRegistra() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = ticketAsignado(agente);
        Map<String, Object> cuerpo = datos("ACCION", "Intento sin permiso");
        seguimiento(null, id, cuerpo).andExpect(status().isUnauthorized());
        seguimiento("token-falso", id, cuerpo).andExpect(status().isUnauthorized());
        seguimiento(laura(), id, cuerpo).andExpect(status().isForbidden());
        seguimiento(administrador(), id, cuerpo).andExpect(status().isForbidden());
        seguimiento(entrar("sofia.rincon@chibchaweb.com", "Chibcha2026*"), id, cuerpo)
                .andExpect(status().isForbidden());
        assertEquals(0, leer(laura(), RUTA_TICKETS + "/" + id).get("seguimientos").size());
    }

    @Test
    void elClienteAjenoNoVeLosSeguimientosDeUnTicketQueNoEsSuyo() throws Exception {
        int agente = agenteEnNivel("N1");
        int id = ticketAsignado(agente);
        seguimiento(tokenAgente(agente), id, datos("COMUNICACION", "Se contacto al cliente"))
                .andExpect(status().isCreated());
        registrarClienteNuevo("1099000444", "ajeno.seguimiento@correo.co");
        String ajeno = entrar("ajeno.seguimiento@correo.co", CONTRASENIA);
        mvc.perform(get(RUTA_TICKETS + "/" + id).header("Authorization", "Bearer " + ajeno))
                .andExpect(status().isNotFound());
        seguimiento(ajeno, id, datos("ACCION", "El cliente intenta anotar")).andExpect(status().isForbidden());
    }
}
