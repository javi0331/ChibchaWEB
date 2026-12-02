package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.servicio.ServicioRegistrador;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasfachadasolicitudes;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class FachadaSolicitudesDominioTest extends BaseApiSolicitudes {

    private static final Set<String> ENDPOINTS_ESPERADOS = Set.of(
            "POST /api/solicitudes-dominio",
            "GET /api/solicitudes-dominio",
            "GET /api/solicitudes-dominio/{id}",
            "POST /api/solicitudes-dominio/{id}/envio",
            "GET /api/registradores");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mapeo;

    @Autowired
    private ServicioRegistrador servicioRegistrador;

    private Set<String> endpointsDelModulo(boolean exigirPermiso) {
        Set<String> encontrados = new TreeSet<>();
        for (var entrada : mapeo.getHandlerMethods().entrySet()) {
            HandlerMethod metodo = entrada.getValue();
            Class<?> tipo = metodo.getBeanType();
            if (tipo != ControladorSolicitudDominio.class && tipo != ControladorRegistrador.class) {
                continue;
            }
            RequestMappingInfo info = entrada.getKey();
            if (exigirPermiso) {
                RequierePermiso permiso = metodo.getMethodAnnotation(RequierePermiso.class);
                assertNotNull(permiso, "Endpoint sin @RequierePermiso: " + metodo);
                assertTrue(permiso.value().length > 0);
                for (String codigo : permiso.value()) {
                    assertTrue(codigo.startsWith("MOD05."), "Permiso fuera del modulo: " + codigo);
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

    @Test
    void todoEndpointDelModuloExigePermisoYNoHayHuerfanos() {
        assertEquals(new TreeSet<>(ENDPOINTS_ESPERADOS), endpointsDelModulo(true));
    }

    @Test
    void ningunEndpointDelModuloResponde200SinSesion() throws Exception {
        mvc.perform(get("/api/registradores")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/solicitudes-dominio")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/solicitudes-dominio/1")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/solicitudes-dominio").contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/solicitudes-dominio/1/envio")).andExpect(status().isUnauthorized());
    }

    @Test
    void elFormularioRecibeLosRegistradoresActivosConSusExtensiones() throws Exception {
        String token = laura();
        JsonNode lista = leer(token, "/api/registradores");
        assertEquals(2, lista.size());
        boolean andino = false;
        for (JsonNode registrador : lista) {
            if (registrador.get("nombre").asText().equals("Registro Andino S.A.S.")) {
                andino = true;
                assertEquals(".co", registrador.get("extensiones").get(0).asText());
                assertEquals(".com.co", registrador.get("extensiones").get(1).asText());
            }
            assertFalse(registrador.has("urlRecepcion"));
            assertFalse(registrador.has("referenciaCredencial"));
        }
        assertTrue(andino);
        assertEquals(1, leer(token, "/api/registradores?extension=.net").size());
        assertEquals(1, leer(token, "/api/registradores?extension=net").size());
        assertEquals(0, leer(token, "/api/registradores?extension=.xyz").size());
        assertEquals(2, leer(administrador(), "/api/registradores").size());
    }

    @Test
    void unRegistradorInactivoNoApareceEnElFormulario() throws Exception {
        Registrador nuevo = servicioRegistrador.crear(new Registrador("Registro Temporal", "https://epp.temporal.co",
                "boveda:temporal", ".temporal"));
        String token = laura();
        assertEquals(1, leer(token, "/api/registradores?extension=.temporal").size());
        nuevo.desactivar();
        servicioRegistrador.actualizar(nuevo);
        assertEquals(0, leer(token, "/api/registradores?extension=.temporal").size());
        mvc.perform(get("/api/registradores").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.nombre == 'Registro Temporal')]").isEmpty());
    }

    @Test
    void elCicloCompletoDeLaFachadaFuncionaDeExtremoAExtremo() throws Exception {
        String token = laura();
        int id = registrarDeLaura("ciclo-completo", ".co");
        assertEquals("REGISTRADA", leer(token, RUTA + "/" + id).get("estado").asText());
        mvc.perform(post(RUTA + "/" + id + "/envio").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(post(RUTA + "/" + id + "/envio").header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENVIADA"));
        assertEquals("ENVIADA", leer(token, RUTA + "/" + id).get("estado").asText());
        assertTrue(ids(leer(token, RUTA + "?estado=ENVIADA")).contains(id));
    }
}
