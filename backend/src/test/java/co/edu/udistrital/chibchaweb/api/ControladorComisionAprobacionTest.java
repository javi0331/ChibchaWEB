package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.RepositorioLiquidacionComision;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasaprobacioncomision;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorComisionAprobacionTest extends BaseApiComisiones {

    private static final String CORREO_FINANCIERO = "marta.aprobacion@chibcha.co";

    private static String tokenFinanciero;
    private static String tokenDistribuidor;
    private static int liquidacionA;
    private static int liquidacionB;
    private static int liquidacionC;

    @Autowired
    private RepositorioLiquidacionComision repositorio;

    @Autowired
    private TransactionTemplate transaccion;

    @BeforeEach
    void preparar() throws Exception {
        if (tokenFinanciero != null) {
            return;
        }
        int a = distribuidorConUnPagoPendiente("905200001", "a@aprobacion.co", "8800000001", "cliente.a@aprobacion.co",
                "aprobaciona");
        int b = distribuidorConUnPagoPendiente("905200002", "b@aprobacion.co", "8800000002", "cliente.b@aprobacion.co",
                "aprobacionb");
        int c = distribuidorConUnPagoPendiente("905200003", "c@aprobacion.co", "8800000003", "cliente.c@aprobacion.co",
                "aprobacionc");
        tokenDistribuidor = entrar("a@aprobacion.co", CONTRASENIA);
        tokenFinanciero = crearEmpleado("6700000001", CORREO_FINANCIERO, "RESPONSABLE_FINANCIERO");
        cobrarYCalcular(tokenFinanciero, tokenDistribuidor, entrar("b@aprobacion.co", CONTRASENIA),
                entrar("c@aprobacion.co", CONTRASENIA));
        liquidacionA = idLiquidacionDe(tokenFinanciero, a);
        liquidacionB = idLiquidacionDe(tokenFinanciero, b);
        liquidacionC = idLiquidacionDe(tokenFinanciero, c);
    }

    private String aprobar(int id) {
        return "/api/comisiones/liquidaciones/" + id + "/aprobar";
    }

    @Test
    void elFinancieroListaLasCalculadasYLasApruebaQuedandoElAprobadorRegistrado() throws Exception {
        JsonNode calculadas = leer(tokenFinanciero, "/api/comisiones/calculadas");
        boolean estaLaB = false;
        for (JsonNode liquidacion : calculadas) {
            assertEquals("CALCULADA", liquidacion.get("estado").asText());
            estaLaB |= liquidacion.get("id").asInt() == liquidacionB;
        }
        assertTrue(estaLaB);

        mvc.perform(post(aprobar(liquidacionB)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(liquidacionB))
                .andExpect(jsonPath("$.estado").value("APROBADA"));

        LiquidacionComision guardada = transaccion.execute(estado -> {
            LiquidacionComision liquidacion = repositorio.buscarPorId(liquidacionB).orElseThrow();
            assertEquals(CORREO_FINANCIERO, liquidacion.getAprobador().getCorreo());
            return liquidacion;
        });
        assertEquals(EstadoLiquidacion.APROBADA, guardada.getEstado());
        assertEquals(FechaHora.ahora().getFecha(), guardada.getFechaAprobacion());
        for (JsonNode liquidacion : leer(tokenFinanciero, "/api/comisiones/calculadas")) {
            assertFalse(liquidacion.get("id").asInt() == liquidacionB);
        }
        assertEquals("APROBADA", leer(tokenFinanciero, LIQUIDACIONES + "?idDistribuidor="
                + guardada.getDistribuidor().getId()).get(0).get("estado").asText());
    }

    @Test
    void aprobarDosVecesOUnaLiquidacionInexistenteRechaza() throws Exception {
        mvc.perform(post(aprobar(liquidacionC)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk());
        mvc.perform(post(aprobar(liquidacionC)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isConflict());
        mvc.perform(post(aprobar(999999)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isNotFound());
    }

    @Test
    void elDistribuidorNiOtrosRolesNiSinSesionPuedenAprobarNiListar() throws Exception {
        assertNotNull(tokenDistribuidor);
        mvc.perform(post(aprobar(liquidacionA)).header("Authorization", "Bearer " + tokenDistribuidor))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/comisiones/calculadas").header("Authorization", "Bearer " + tokenDistribuidor))
                .andExpect(status().isForbidden());
        mvc.perform(post(aprobar(liquidacionA)).header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isForbidden());
        mvc.perform(post(aprobar(liquidacionA)).header("Authorization", "Bearer " + laura()))
                .andExpect(status().isForbidden());
        mvc.perform(post(aprobar(liquidacionA))).andExpect(status().isUnauthorized());
        mvc.perform(post(aprobar(liquidacionA)).header("Authorization", "Bearer falso"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/comisiones/calculadas")).andExpect(status().isUnauthorized());
    }

    @Test
    void elIdentificadorDelAprobadorEnElCuerpoSeIgnora() throws Exception {
        mvc.perform(post(aprobar(liquidacionA)).contentType("application/json").content("{\"idEmpleado\":1}")
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk());
        transaccion.executeWithoutResult(estado -> assertEquals(CORREO_FINANCIERO,
                repositorio.buscarPorId(liquidacionA).orElseThrow().getAprobador().getCorreo()));
    }
}
