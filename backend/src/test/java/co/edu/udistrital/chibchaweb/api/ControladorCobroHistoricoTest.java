package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebashistoricopagos;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorCobroHistoricoTest extends BaseApiSolicitudes {

    private static final String HISTORICO = "/api/cobros/historico";

    private static String tokenUno;
    private static String tokenDos;
    private static String tokenFinanciero;
    private static int idUno;
    private static int idDos;

    private static String hoy() {
        return LocalDate.now(ZoneOffset.UTC).toString();
    }

    private String financiero() throws Exception {
        String correo = "diana.historico@chibcha.co";
        try {
            return entrar(correo, CONTRASENIA);
        } catch (AssertionError e) {
            Map<String, Object> empleado = new LinkedHashMap<>();
            empleado.put("tipoDocumento", "CC");
            empleado.put("numeroDocumento", "6400000001");
            empleado.put("nombres", "Diana");
            empleado.put("apellidos", "Historico");
            empleado.put("correo", correo);
            empleado.put("telefono", "+573001112266");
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

    private void crearSitio(String token, String nombre) throws Exception {
        mvc.perform(post("/api/sitios-web").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(json.writeValueAsString(Map.of("nombre", nombre, "plataforma", "UNIX",
                                "idPaquete", 2, "idPlan", 2))))
                .andExpect(status().isCreated());
    }

    @BeforeEach
    void preparar() throws Exception {
        if (tokenFinanciero != null) {
            return;
        }
        idUno = registrarClienteNuevo("8400000001", "uno@historico.co");
        idDos = registrarClienteNuevo("8400000002", "dos@historico.co");
        tokenUno = entrar("uno@historico.co", CONTRASENIA);
        tokenDos = entrar("dos@historico.co", CONTRASENIA);
        crearSitio(tokenUno, "historicouno");
        crearSitio(tokenDos, "historicodos");
        tokenFinanciero = financiero();
        mvc.perform(post("/api/cobros/ciclo?fecha=" + hoy()).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk());
        for (String token : new String[] {tokenUno, tokenDos}) {
            int idOrden = leer(token, "/api/ordenes-cobro").get(0).get("id").asInt();
            mvc.perform(post("/api/ordenes-cobro/" + idOrden + "/cobrar")
                            .header("Authorization", "Bearer " + tokenFinanciero))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void elFinancieroBuscaAlPagadorPorNombreDocumentoOCorreoYNadieMasPuede() throws Exception {
        JsonNode porCorreo = leer(tokenFinanciero, "/api/cobros/pagadores?texto=uno@historico");
        assertEquals(1, porCorreo.size());
        assertEquals(idUno, porCorreo.get(0).get("id").asInt());
        assertEquals("CLIENTE", porCorreo.get(0).get("tipo").asText());
        JsonNode porDocumento = leer(tokenFinanciero, "/api/cobros/pagadores?texto=8400000002");
        assertEquals(1, porDocumento.size());
        assertEquals(idDos, porDocumento.get(0).get("id").asInt());
        assertTrue(leer(tokenFinanciero, "/api/cobros/pagadores?texto=zzzinexistente").isEmpty());
        mvc.perform(get("/api/cobros/pagadores").param("texto", "  ").header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/cobros/pagadores?texto=uno").header("Authorization", "Bearer " + tokenUno))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/cobros/pagadores?texto=uno")).andExpect(status().isUnauthorized());
    }

    @Test
    void elClienteVeSoloSusPagosConElMedioEnmascarado() throws Exception {
        String cuerpo = mvc.perform(get(HISTORICO).header("Authorization", "Bearer " + tokenUno))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode pagos = json.readTree(cuerpo);
        assertEquals(1, pagos.size());
        assertEquals("VISA **** 1111", pagos.get(0).get("medioPago").asText());
        assertEquals("APROBADO", pagos.get(0).get("estado").asText());
        assertTrue(pagos.get(0).get("fechaHora").asText().startsWith(hoy().substring(0, 4)));
        assertFalse(cuerpo.contains("4111111111111111"));
        assertFalse(cuerpo.toLowerCase().contains("cvv"));
        assertEquals(1, leer(tokenUno, HISTORICO + "?idContratante=" + idUno).size());
        assertEquals(1, leer(tokenDos, HISTORICO).size());
    }

    @Test
    void consultarElHistoricoDeUnAjenoRespondeNoEncontrado() throws Exception {
        mvc.perform(get(HISTORICO + "?idContratante=" + idDos).header("Authorization", "Bearer " + tokenUno))
                .andExpect(status().isNotFound());
        mvc.perform(get(HISTORICO + "?idContratante=999999").header("Authorization", "Bearer " + tokenUno))
                .andExpect(status().isNotFound());
    }

    @Test
    void elEmpleadoConCobrarVeElHistoricoDeCualquierContratante() throws Exception {
        JsonNode deUno = leer(tokenFinanciero, HISTORICO + "?idContratante=" + idUno);
        JsonNode deDos = leer(tokenFinanciero, HISTORICO + "?idContratante=" + idDos);
        assertEquals(1, deUno.size());
        assertEquals(1, deDos.size());
        assertFalse(deUno.get(0).get("referencia").asText().equals(deDos.get(0).get("referencia").asText()));
        assertEquals(0, leer(tokenFinanciero, HISTORICO + "?idContratante=999999").size());
        mvc.perform(get(HISTORICO).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elFiltroPorPeriodoIncluyeLosLimites() throws Exception {
        String hoy = hoy();
        String ayer = LocalDate.now(ZoneOffset.UTC).minusDays(1).toString();
        String manana = LocalDate.now(ZoneOffset.UTC).plusDays(1).toString();
        assertEquals(1, leer(tokenUno, HISTORICO + "?desde=" + hoy + "&hasta=" + hoy).size());
        assertEquals(1, leer(tokenUno, HISTORICO + "?desde=" + ayer + "&hasta=" + manana).size());
        assertEquals(0, leer(tokenUno, HISTORICO + "?desde=2020-01-01&hasta=" + ayer).size());
        assertEquals(0, leer(tokenUno, HISTORICO + "?desde=" + manana + "&hasta=2099-12-31").size());
        mvc.perform(get(HISTORICO + "?desde=" + hoy).header("Authorization", "Bearer " + tokenUno))
                .andExpect(status().isBadRequest());
        mvc.perform(get(HISTORICO + "?desde=" + manana + "&hasta=" + ayer)
                        .header("Authorization", "Bearer " + tokenUno))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sinSesionOSinPermisoSeRechaza() throws Exception {
        mvc.perform(get(HISTORICO)).andExpect(status().isUnauthorized());
        mvc.perform(get(HISTORICO).header("Authorization", "Bearer falso")).andExpect(status().isUnauthorized());
        mvc.perform(get(HISTORICO).header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isForbidden());
    }
}
