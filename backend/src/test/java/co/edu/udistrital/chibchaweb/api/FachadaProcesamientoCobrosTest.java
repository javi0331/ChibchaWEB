package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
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

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasfachadacobros;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class FachadaProcesamientoCobrosTest extends BaseApiSolicitudes {

    private static final Set<String> ENDPOINTS_ESPERADOS = Set.of(
            "POST /api/cobros/ciclo",
            "POST /api/cobros/cobrar",
            "POST /api/ordenes-cobro/{id}/cobrar",
            "GET /api/ordenes-cobro",
            "GET /api/ordenes-cobro/{id}",
            "GET /api/cobros/historico",
            "GET /api/cobros/pagadores",
            "GET /api/cobros/pagos",
            "POST /api/pagos/{referencia}/verificacion");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mapeo;

    private String financiero() throws Exception {
        String correo = "elena.fachada@chibcha.co";
        try {
            return entrar(correo, CONTRASENIA);
        } catch (AssertionError e) {
            Map<String, Object> empleado = new LinkedHashMap<>();
            empleado.put("tipoDocumento", "CC");
            empleado.put("numeroDocumento", "6500000001");
            empleado.put("nombres", "Elena");
            empleado.put("apellidos", "Fachada");
            empleado.put("correo", correo);
            empleado.put("telefono", "+573001112277");
            empleado.put("cargo", "Analista de cobros");
            empleado.put("area", "Financiera");
            empleado.put("fechaIngreso", "2026-03-01");
            empleado.put("rol", "RESPONSABLE_FINANCIERO");
            empleado.put("contrasenia", CONTRASENIA);
            mvc.perform(post("/api/empleados").contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", "Bearer " + administrador())
                            .content(json.writeValueAsString(empleado)))
                    .andExpect(status().isCreated());
            return entrar(correo, CONTRASENIA);
        }
    }

    private Set<String> endpointsDelModulo(boolean exigirPermiso) {
        Set<String> encontrados = new TreeSet<>();
        for (var entrada : mapeo.getHandlerMethods().entrySet()) {
            HandlerMethod metodo = entrada.getValue();
            if (metodo.getBeanType() != ControladorCobro.class) {
                continue;
            }
            RequestMappingInfo info = entrada.getKey();
            if (exigirPermiso) {
                RequierePermiso permiso = metodo.getMethodAnnotation(RequierePermiso.class);
                assertNotNull(permiso, "Endpoint sin @RequierePermiso: " + metodo);
                assertTrue(permiso.value().length > 0);
                for (String codigo : permiso.value()) {
                    assertTrue(codigo.startsWith("MOD04."), "Permiso fuera del modulo: " + codigo);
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
        mvc.perform(post("/api/cobros/ciclo")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/cobros/cobrar")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/ordenes-cobro/1/cobrar")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/ordenes-cobro")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/ordenes-cobro/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/cobros/historico")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/pagos/REF/verificacion")).andExpect(status().isUnauthorized());
    }

    @Test
    void cadaRolSoloAlcanzaLasOperacionesDeSuPermiso() throws Exception {
        String cliente = laura();
        String administrador = administrador();
        String financiero = financiero();
        for (String ruta : new String[] {"/api/cobros/ciclo", "/api/cobros/cobrar", "/api/ordenes-cobro/1/cobrar",
                "/api/pagos/REF/verificacion"}) {
            mvc.perform(post(ruta).header("Authorization", "Bearer " + cliente)).andExpect(status().isForbidden());
            mvc.perform(post(ruta).header("Authorization", "Bearer " + administrador)).andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/ordenes-cobro").header("Authorization", "Bearer " + cliente)).andExpect(status().isOk());
        mvc.perform(get("/api/cobros/historico").header("Authorization", "Bearer " + cliente))
                .andExpect(status().isOk());
        mvc.perform(get("/api/ordenes-cobro").header("Authorization", "Bearer " + administrador))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/cobros/historico").header("Authorization", "Bearer " + administrador))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/ordenes-cobro").header("Authorization", "Bearer " + financiero))
                .andExpect(status().isOk());
    }

    @Test
    void elCicloCompletoDeLaFachadaFuncionaDeExtremoAExtremo() throws Exception {
        int idCliente = registrarClienteNuevo("8500000001", "fachada@cobros.co");
        String cliente = entrar("fachada@cobros.co", CONTRASENIA);
        mvc.perform(post("/api/sitios-web").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + cliente)
                        .content(json.writeValueAsString(Map.of("nombre", "tiendafachada", "plataforma", "UNIX",
                                "idPaquete", 2, "idPlan", 2))))
                .andExpect(status().isCreated());
        String financiero = financiero();
        String hoy = LocalDate.now(ZoneOffset.UTC).toString();

        mvc.perform(post("/api/cobros/ciclo?fecha=" + hoy).header("Authorization", "Bearer " + financiero))
                .andExpect(status().isOk());
        JsonNode ordenes = leer(cliente, "/api/ordenes-cobro");
        assertEquals(1, ordenes.size());
        assertEquals("PENDIENTE", ordenes.get(0).get("estado").asText());
        int idOrden = ordenes.get(0).get("id").asInt();
        assertEquals(0, leer(cliente, "/api/cobros/historico").size());

        mvc.perform(post("/api/ordenes-cobro/" + idOrden + "/cobrar").header("Authorization", "Bearer " + cliente))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/ordenes-cobro/" + idOrden + "/cobrar").header("Authorization", "Bearer " + financiero))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADO"))
                .andExpect(jsonPath("$.medioPago").value("VISA **** 1111"));

        assertEquals("PAGADA", leer(cliente, "/api/ordenes-cobro/" + idOrden).get("estado").asText());
        JsonNode historico = leer(cliente, "/api/cobros/historico");
        assertEquals(1, historico.size());
        assertEquals("APROBADO", historico.get(0).get("estado").asText());
        assertEquals(1, leer(financiero, "/api/cobros/historico?idContratante=" + idCliente).size());
    }
}
