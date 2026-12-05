package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod06.servicio.ServicioComision;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.CannotCreateTransactionException;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebaschequeapi;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorComisionChequeTest extends BaseApiComisiones {

    private static final String SIN_CHEQUE = "/api/comisiones/aprobadas-sin-cheque";

    private static String tokenFinanciero;
    private static String tokenDistribuidor;
    private static int idDistribuidorA;
    private static int liquidacionA;
    private static int liquidacionB;
    private static int liquidacionC;
    private static int liquidacionD;

    @MockitoSpyBean
    private ServicioComision servicioComision;

    @BeforeEach
    void preparar() throws Exception {
        if (tokenFinanciero != null) {
            return;
        }
        idDistribuidorA = distribuidorConUnPagoPendiente("905300001", "a@cheque.co", "8900000001", "cliente.a@cheque.co",
                "chequea");
        int b = distribuidorConUnPagoPendiente("905300002", "b@cheque.co", "8900000002", "cliente.b@cheque.co",
                "chequeb");
        int c = distribuidorConUnPagoPendiente("905300003", "c@cheque.co", "8900000003", "cliente.c@cheque.co",
                "chequec");
        int d = distribuidorConUnPagoPendiente("905300004", "d@cheque.co", "8900000004", "cliente.d@cheque.co",
                "chequed");
        tokenDistribuidor = entrar("a@cheque.co", CONTRASENIA);
        tokenFinanciero = crearEmpleado("6800000001", "olga.cheque@chibcha.co", "RESPONSABLE_FINANCIERO");
        cobrarYCalcular(tokenFinanciero, tokenDistribuidor, entrar("b@cheque.co", CONTRASENIA),
                entrar("c@cheque.co", CONTRASENIA), entrar("d@cheque.co", CONTRASENIA));
        liquidacionA = idLiquidacionDe(tokenFinanciero, idDistribuidorA);
        liquidacionB = idLiquidacionDe(tokenFinanciero, b);
        liquidacionC = idLiquidacionDe(tokenFinanciero, c);
        liquidacionD = idLiquidacionDe(tokenFinanciero, d);
        for (int id : new int[] {liquidacionA, liquidacionB, liquidacionC}) {
            mvc.perform(post(LIQUIDACIONES + "/" + id + "/aprobar").header("Authorization", "Bearer " + tokenFinanciero))
                    .andExpect(status().isOk());
        }
    }

    private String cheque(int id) {
        return LIQUIDACIONES + "/" + id + "/cheque";
    }

    @Test
    void giraElChequeConElValorExactoElBeneficiarioYElValorEnLetras() throws Exception {
        boolean estaEnLaLista = false;
        for (JsonNode liquidacion : leer(tokenFinanciero, SIN_CHEQUE)) {
            assertEquals("APROBADA", liquidacion.get("estado").asText());
            estaEnLaLista |= liquidacion.get("id").asInt() == liquidacionA;
        }
        assertTrue(estaEnLaLista);

        mvc.perform(post(cheque(liquidacionA)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.consecutivo").value(org.hamcrest.Matchers.matchesPattern("CH-[0-9]{6}")))
                .andExpect(jsonPath("$.beneficiario").value("Beneficiario 905300001 SAS"))
                .andExpect(jsonPath("$.valor").value(13990.00))
                .andExpect(jsonPath("$.moneda").value("COP"))
                .andExpect(jsonPath("$.valorEnLetras").value("TRECE MIL NOVECIENTOS NOVENTA PESOS M/CTE"))
                .andExpect(jsonPath("$.fecha").value(hoy()))
                .andExpect(jsonPath("$.estado").value("GIRADO"))
                .andExpect(jsonPath("$.idLiquidacion").value(liquidacionA));

        assertEquals("GIRADA", leer(tokenFinanciero, LIQUIDACIONES + "?idDistribuidor=" + idDistribuidorA)
                .get(0).get("estado").asText());
        for (JsonNode liquidacion : leer(tokenFinanciero, SIN_CHEQUE)) {
            assertFalse(liquidacion.get("id").asInt() == liquidacionA);
        }
        String propias = mvc.perform(get(LIQUIDACIONES).header("Authorization", "Bearer " + tokenDistribuidor))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertFalse(propias.contains("CH-"));
        assertFalse(propias.contains("Beneficiario 905300001"));
    }

    @Test
    void girarDosVecesOUnaNoAprobadaOInexistenteRechaza() throws Exception {
        mvc.perform(post(cheque(liquidacionB)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isCreated());
        mvc.perform(post(cheque(liquidacionB)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isConflict());
        mvc.perform(post(cheque(liquidacionD)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isConflict());
        mvc.perform(post(cheque(999999)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isNotFound());
        assertEquals("CALCULADA", leer(tokenFinanciero, LIQUIDACIONES + "?estado=CALCULADA").get(0)
                .get("estado").asText());
    }

    @Test
    void elDistribuidorOtrosRolesYSinSesionNoPuedenGirarNiListar() throws Exception {
        mvc.perform(post(cheque(liquidacionC)).header("Authorization", "Bearer " + tokenDistribuidor))
                .andExpect(status().isForbidden());
        mvc.perform(get(SIN_CHEQUE).header("Authorization", "Bearer " + tokenDistribuidor))
                .andExpect(status().isForbidden());
        mvc.perform(post(cheque(liquidacionC)).header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isForbidden());
        mvc.perform(post(cheque(liquidacionC)).header("Authorization", "Bearer " + laura()))
                .andExpect(status().isForbidden());
        mvc.perform(get(SIN_CHEQUE).header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isForbidden());
        mvc.perform(post(cheque(liquidacionC))).andExpect(status().isUnauthorized());
        mvc.perform(post(cheque(liquidacionC)).header("Authorization", "Bearer falso"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(SIN_CHEQUE)).andExpect(status().isUnauthorized());
    }

    @Test
    void siLaBaseNoRespondeInformaServicioNoDisponibleConEstado503() throws Exception {
        doThrow(new DataAccessResourceFailureException("base caida")).when(servicioComision).generarCheque(any());
        mvc.perform(post(cheque(liquidacionC)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensaje").value("Servicio no disponible, reintente más tarde."));
        doThrow(new CannotCreateTransactionException("sin conexion")).when(servicioComision).generarCheque(any());
        mvc.perform(post(cheque(liquidacionC)).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isServiceUnavailable());
    }
}
