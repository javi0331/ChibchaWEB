package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasfachadasoportetickets;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class FachadaSoporteTicketsTest extends BaseApiTickets {

    private static final Set<String> ENDPOINTS_ESPERADOS = Set.of(
            "POST /api/tickets",
            "GET /api/tickets",
            "GET /api/tickets/categorias",
            "GET /api/tickets/sitios-cartera",
            "GET /api/tickets/{id}",
            "POST /api/tickets/{id}/escalamiento",
            "POST /api/tickets/{id}/seguimientos",
            "POST /api/tickets/{id}/cierre",
            "PUT /api/niveles-soporte/{idNivel}/agentes/{idAgente}");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mapeo;

    private Set<String> endpointsDelModulo(boolean exigirPermiso) {
        Set<String> encontrados = new TreeSet<>();
        for (var entrada : mapeo.getHandlerMethods().entrySet()) {
            HandlerMethod metodo = entrada.getValue();
            Class<?> tipo = metodo.getBeanType();
            if (tipo != ControladorTicket.class && tipo != ControladorNivelSoporte.class) {
                continue;
            }
            RequestMappingInfo info = entrada.getKey();
            if (exigirPermiso) {
                RequierePermiso permiso = metodo.getMethodAnnotation(RequierePermiso.class);
                assertNotNull(permiso, "Endpoint sin @RequierePermiso: " + metodo);
                assertTrue(permiso.value().length > 0);
                for (String codigo : permiso.value()) {
                    assertTrue(codigo.startsWith("MOD07."), "Permiso fuera del modulo: " + codigo);
                }
                assertFalse(metodo.hasMethodAnnotation(Publico.class));
                assertFalse(metodo.hasMethodAnnotation(SoloSesion.class));
            }
            for (var metodoHttp : info.getMethodsCondition().getMethods()) {
                for (String ruta : info.getPathPatternsCondition().getPatternValues()) {
                    encontrados.add(metodoHttp + " " + ruta);
                }
            }
        }
        return encontrados;
    }

    private JsonNode enviar(String token, String ruta, Object cuerpo) throws Exception {
        String respuesta = mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(json.writeValueAsString(cuerpo)))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta);
    }

    @Test
    void todoEndpointDelModuloExigePermisoYNoHayHuerfanos() {
        assertEquals(new TreeSet<>(ENDPOINTS_ESPERADOS), endpointsDelModulo(true));
    }

    @Test
    void ningunEndpointDelModuloResponde200SinSesion() throws Exception {
        mvc.perform(get(RUTA_TICKETS)).andExpect(status().isUnauthorized());
        mvc.perform(get(RUTA_TICKETS + "/categorias")).andExpect(status().isUnauthorized());
        mvc.perform(get(RUTA_TICKETS + "/1")).andExpect(status().isUnauthorized());
        mvc.perform(post(RUTA_TICKETS).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(RUTA_TICKETS + "/1/escalamiento").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(RUTA_TICKETS + "/1/seguimientos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(RUTA_TICKETS + "/1/cierre").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/niveles-soporte/1/agentes/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void elCicloCompletoDeSoporteFuncionaDeExtremoAExtremo() throws Exception {
        String administrador = administrador();
        int agenteN1 = crearAgente();
        int agenteN2 = crearAgente();
        mvc.perform(put("/api/niveles-soporte/" + idNivel("N1") + "/agentes/" + agenteN1)
                        .header("Authorization", "Bearer " + administrador))
                .andExpect(status().isNoContent());
        mvc.perform(put("/api/niveles-soporte/" + idNivel("N2") + "/agentes/" + agenteN2)
                        .header("Authorization", "Bearer " + administrador))
                .andExpect(status().isNoContent());

        String laura = laura();
        JsonNode radicado = radicarDeLaura("Correo");
        int id = radicado.get("id").asInt();
        assertEquals("ASIGNADO", radicado.get("estado").asText());
        assertEquals("N1", radicado.get("nivel").asText());
        assertNotNull(radicado.get("agenteAsignado").asText());
        assertEquals(1, leer(laura, RUTA_TICKETS + "?estado=ASIGNADO&nivel=N1").size());

        String tokenN1 = tokenAgente(agenteN1);
        assertEquals(id, leer(tokenN1, RUTA_TICKETS).get(0).get("id").asInt());
        mvc.perform(post(RUTA_TICKETS + "/" + id + "/seguimientos").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + tokenN1)
                        .content(json.writeValueAsString(Map.of("tipo", "ACCION",
                                "descripcion", "Se reviso el servidor de correo"))))
                .andExpect(status().isCreated());
        mvc.perform(post(RUTA_TICKETS + "/" + id + "/seguimientos").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + tokenN1)
                        .content(json.writeValueAsString(Map.of("tipo", "COMUNICACION",
                                "descripcion", "Se informo al cliente del avance"))))
                .andExpect(status().isCreated());

        mvc.perform(post(RUTA_TICKETS + "/" + id + "/escalamiento").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + tokenN1)
                        .content(json.writeValueAsString(Map.of("motivo", "Requiere un especialista en correo"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nivel").value("N2"))
                .andExpect(jsonPath("$.estado").value("ASIGNADO"));
        assertEquals(0, leer(tokenN1, RUTA_TICKETS).size());

        String tokenN2 = tokenAgente(agenteN2);
        assertEquals(id, leer(tokenN2, RUTA_TICKETS).get(0).get("id").asInt());
        mvc.perform(post(RUTA_TICKETS + "/" + id + "/cierre").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + laura)
                        .content(json.writeValueAsString(Map.of("solucion", "Intento del cliente"))))
                .andExpect(status().isForbidden());
        JsonNode cerrado = enviar(tokenN2, RUTA_TICKETS + "/" + id + "/cierre",
                Map.of("solucion", "Se reconfiguro el buzon y el correo volvio a enviar"));
        assertEquals("CERRADO", cerrado.get("estado").asText());

        JsonNode paraElCliente = leer(laura, RUTA_TICKETS + "/" + id);
        assertEquals("CERRADO", paraElCliente.get("estado").asText());
        assertEquals("N2", paraElCliente.get("nivel").asText());
        assertNotEquals(radicado.get("agenteAsignado").asText(), paraElCliente.get("agenteAsignado").asText());
        assertFalse(paraElCliente.get("fechaCierre").isNull());
        JsonNode paraElPersonal = leer(administrador, RUTA_TICKETS + "/" + id);
        assertEquals(4, paraElPersonal.get("seguimientos").size());
        assertEquals("CIERRE", paraElPersonal.get("seguimientos").get(3).get("tipo").asText());
        assertEquals(id, leer(administrador, RUTA_TICKETS + "?estado=CERRADO&nivel=N2").get(0).get("id").asInt());
        assertEquals(0, leer(laura, RUTA_TICKETS + "?estado=ASIGNADO").size());
    }
}
