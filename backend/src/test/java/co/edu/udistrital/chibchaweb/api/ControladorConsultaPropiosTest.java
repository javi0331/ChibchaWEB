package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasconsultapropios;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorConsultaPropiosTest extends BaseApiComisiones {

    private static final String BASE = "/api/consultas";

    private int radicarDeCartera(String tokenCliente) throws Exception {
        int idSitio = json.readTree(mvc.perform(post("/api/sitios-web").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + tokenCliente)
                        .content(json.writeValueAsString(Map.of("nombre", "ticketpropios" + System.nanoTime(),
                                "plataforma", "UNIX", "idPaquete", 2, "idPlan", 2))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asInt();
        int idCategoria = leer(tokenCliente, "/api/tickets/categorias").get(0).get("id").asInt();
        String cuerpo = mvc.perform(post("/api/tickets").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + tokenCliente)
                        .content(json.writeValueAsString(Map.of("idSitioWeb", idSitio, "idCategoria", idCategoria,
                                "descripcion", "El servicio presenta fallas desde hace horas"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("id").asInt();
    }

    private void prohibido(String token, String ruta) throws Exception {
        mvc.perform(get(BASE + ruta).header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
    }

    @Test
    void elDistribuidorVeSoloSusPropiosPagosTicketsYLiquidaciones() throws Exception {
        int idA = distribuidorConUnPagoPendiente("905500001", "a@propios.co", "8960000001", "cliente.a@propios.co",
                "propiosa");
        int idB = distribuidorConUnPagoPendiente("905500002", "b@propios.co", "8960000002", "cliente.b@propios.co",
                "propiosb");
        String tokenA = entrar("a@propios.co", CONTRASENIA);
        String tokenB = entrar("b@propios.co", CONTRASENIA);
        String financiero = crearEmpleado("6910000001", "pilar.propios@chibcha.co", "RESPONSABLE_FINANCIERO");
        int ticketCartera = radicarDeCartera(entrar("cliente.a@propios.co", CONTRASENIA));
        cobrarYCalcular(financiero, tokenA, tokenB);

        JsonNode pagosA = leer(tokenA, BASE + "/mis-pagos");
        assertEquals(1, pagosA.size());
        assertEquals(1, leer(tokenB, BASE + "/mis-pagos").size());
        assertFalse(pagosA.get(0).get("medioPago").asText().contains("4111111111111111"));
        assertTrue(pagosA.get(0).get("medioPago").asText().contains("1111"));
        assertFalse(pagosA.toString().contains("cliente.a@propios.co"));
        String idPagoA = pagosA.get(0).get("referencia").asText();
        assertFalse(leer(tokenB, BASE + "/mis-pagos").toString().contains(idPagoA));

        JsonNode ticketsA = leer(tokenA, BASE + "/mis-tickets");
        for (JsonNode ticket : ticketsA) {
            assertTrue(ticket.get("id").asInt() != ticketCartera);
            assertFalse(ticket.has("seguimientos"));
        }
        assertEquals(0, ticketsA.size());
        assertEquals(0, leer(tokenB, BASE + "/mis-tickets").size());

        assertEquals(0, leer(tokenA, BASE + "/mis-liquidaciones").size());
        int idLiquidacionA = idLiquidacionDe(financiero, idA);
        mvc.perform(post(LIQUIDACIONES + "/" + idLiquidacionA + "/aprobar").header("Authorization", "Bearer " + financiero))
                .andExpect(status().isOk());
        JsonNode liquidacionesA = leer(tokenA, BASE + "/mis-liquidaciones");
        assertEquals(1, liquidacionesA.size());
        assertEquals("APROBADA", liquidacionesA.get(0).get("estado").asText());
        assertEquals(idLiquidacionA, liquidacionesA.get(0).get("id").asInt());
        assertEquals(0, leer(tokenB, BASE + "/mis-liquidaciones").size());
        assertTrue(idA != idB);
    }

    @Test
    void quienNoEsDistribuidorRecibe403YSinSesion401() throws Exception {
        distribuidorConUnPagoPendiente("905500003", "c@propios.co", "8960000003", "cliente.c@propios.co", "propiosc");
        String financiero = crearEmpleado("6910000002", "ana.propios@chibcha.co", "RESPONSABLE_FINANCIERO");
        String cliente = laura();
        String administrador = administrador();
        for (String ruta : new String[] {"/mis-pagos", "/mis-tickets", "/mis-liquidaciones"}) {
            prohibido(financiero, ruta);
            prohibido(cliente, ruta);
            prohibido(administrador, ruta);
            mvc.perform(get(BASE + ruta)).andExpect(status().isUnauthorized());
        }
    }
}
