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

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasfachadacomisiones;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class FachadaComisionesChequesTest extends BaseApiComisiones {

    private static final Set<String> ENDPOINTS_ESPERADOS = Set.of(
            "POST /api/comisiones/calcular",
            "GET /api/comisiones/liquidaciones",
            "GET /api/comisiones/calculadas",
            "POST /api/comisiones/liquidaciones/{id}/aprobar",
            "GET /api/comisiones/aprobadas-sin-cheque",
            "POST /api/comisiones/liquidaciones/{id}/cheque");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mapeo;

    private Set<String> endpointsDelModulo(boolean exigirPermiso) {
        Set<String> encontrados = new TreeSet<>();
        for (var entrada : mapeo.getHandlerMethods().entrySet()) {
            HandlerMethod metodo = entrada.getValue();
            if (metodo.getBeanType() != ControladorComision.class) {
                continue;
            }
            RequestMappingInfo info = entrada.getKey();
            if (exigirPermiso) {
                RequierePermiso permiso = metodo.getMethodAnnotation(RequierePermiso.class);
                assertNotNull(permiso, "Endpoint sin @RequierePermiso: " + metodo);
                assertTrue(permiso.value().length > 0);
                for (String codigo : permiso.value()) {
                    assertTrue(codigo.startsWith("MOD06."), "Permiso fuera del modulo: " + codigo);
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
    void todoEndpointDelModuloExigePermisoMod06YNoHayHuerfanos() {
        assertEquals(new TreeSet<>(ENDPOINTS_ESPERADOS), endpointsDelModulo(true));
    }

    @Test
    void ningunEndpointDelModuloResponde200SinSesion() throws Exception {
        mvc.perform(post("/api/comisiones/calcular?desde=2026-01-01&hasta=2026-01-31")).andExpect(status().isUnauthorized());
        mvc.perform(get(LIQUIDACIONES)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/comisiones/calculadas")).andExpect(status().isUnauthorized());
        mvc.perform(post(LIQUIDACIONES + "/1/aprobar")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/comisiones/aprobadas-sin-cheque")).andExpect(status().isUnauthorized());
        mvc.perform(post(LIQUIDACIONES + "/1/cheque")).andExpect(status().isUnauthorized());
    }

    @Test
    void cadaRolSoloAlcanzaLasOperacionesDeSuPermiso() throws Exception {
        distribuidorConUnPagoPendiente("905400001", "roles@fachada.co", "8600000001",
                "cliente.roles@fachada.co", "fachadaroles");
        String distribuidor = entrar("roles@fachada.co", CONTRASENIA);
        String financiero = crearEmpleado("6900000001", "roles.fachada@chibcha.co", "RESPONSABLE_FINANCIERO");
        String administrador = administrador();
        String cliente = laura();
        for (String sinPermiso : new String[] {distribuidor, administrador, cliente}) {
            mvc.perform(post("/api/comisiones/calcular?desde=2026-01-01&hasta=2026-01-31")
                    .header("Authorization", "Bearer " + sinPermiso)).andExpect(status().isForbidden());
            mvc.perform(get("/api/comisiones/calculadas").header("Authorization", "Bearer " + sinPermiso))
                    .andExpect(status().isForbidden());
            mvc.perform(post(LIQUIDACIONES + "/1/aprobar").header("Authorization", "Bearer " + sinPermiso))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/comisiones/aprobadas-sin-cheque").header("Authorization", "Bearer " + sinPermiso))
                    .andExpect(status().isForbidden());
            mvc.perform(post(LIQUIDACIONES + "/1/cheque").header("Authorization", "Bearer " + sinPermiso))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get(LIQUIDACIONES).header("Authorization", "Bearer " + distribuidor)).andExpect(status().isOk());
        mvc.perform(get(LIQUIDACIONES).header("Authorization", "Bearer " + administrador))
                .andExpect(status().isForbidden());
        mvc.perform(get(LIQUIDACIONES).header("Authorization", "Bearer " + cliente)).andExpect(status().isForbidden());
        mvc.perform(get(LIQUIDACIONES).header("Authorization", "Bearer " + financiero)).andExpect(status().isOk());
    }

    @Test
    void elCicloCompletoDeLaFachadaFuncionaDeExtremoAExtremo() throws Exception {
        int idDistribuidor = distribuidorConUnPagoPendiente("905400002", "ciclo@fachada.co", "8600000002",
                "cliente.ciclo@fachada.co", "fachadaciclo");
        String distribuidor = entrar("ciclo@fachada.co", CONTRASENIA);
        String financiero = crearEmpleado("6900000002", "ciclo.fachada@chibcha.co", "RESPONSABLE_FINANCIERO");

        cobrarYCalcular(financiero, distribuidor);
        int idLiquidacion = idLiquidacionDe(financiero, idDistribuidor);
        assertEquals(0, leer(distribuidor, LIQUIDACIONES).size());
        JsonNode propia = leer(financiero, LIQUIDACIONES + "?idDistribuidor=" + idDistribuidor).get(0);
        assertEquals("CALCULADA", propia.get("estado").asText());
        assertEquals(0, new java.math.BigDecimal("13990.00").compareTo(propia.get("valorComision").decimalValue()));
        assertTrue(ids(leer(financiero, "/api/comisiones/calculadas")).contains(idLiquidacion));
        mvc.perform(post(LIQUIDACIONES + "/" + idLiquidacion + "/cheque").header("Authorization", "Bearer " + financiero))
                .andExpect(status().isConflict());

        mvc.perform(post(LIQUIDACIONES + "/" + idLiquidacion + "/aprobar").header("Authorization", "Bearer " + financiero))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("APROBADA"));
        assertFalse(ids(leer(financiero, "/api/comisiones/calculadas")).contains(idLiquidacion));
        assertTrue(ids(leer(financiero, "/api/comisiones/aprobadas-sin-cheque")).contains(idLiquidacion));

        mvc.perform(post(LIQUIDACIONES + "/" + idLiquidacion + "/cheque").header("Authorization", "Bearer " + financiero))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.beneficiario").value("Beneficiario 905400002 SAS"))
                .andExpect(jsonPath("$.valorEnLetras").value("TRECE MIL NOVECIENTOS NOVENTA PESOS M/CTE"))
                .andExpect(jsonPath("$.estado").value("GIRADO"));
        assertFalse(ids(leer(financiero, "/api/comisiones/aprobadas-sin-cheque")).contains(idLiquidacion));
        assertEquals("GIRADA", leer(distribuidor, LIQUIDACIONES).get(0).get("estado").asText());
    }
}
