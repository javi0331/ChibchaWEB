package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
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

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebascomision;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorComisionTest extends BaseApiSolicitudes {

    private static final String CALCULAR = "/api/comisiones/calcular";
    private static final String LIQUIDACIONES = "/api/comisiones/liquidaciones";

    private static String tokenFinanciero;
    private static String tokenUno;
    private static String tokenDos;
    private static int idUno;
    private static int idDos;

    private static String hoy() {
        return LocalDate.now(ZoneOffset.UTC).toString();
    }

    private String financiero() throws Exception {
        String correo = "fernando.comisiones@chibcha.co";
        Map<String, Object> empleado = new LinkedHashMap<>();
        empleado.put("tipoDocumento", "CC");
        empleado.put("numeroDocumento", "6600000001");
        empleado.put("nombres", "Fernando");
        empleado.put("apellidos", "Comisiones");
        empleado.put("correo", correo);
        empleado.put("telefono", "+573001112288");
        empleado.put("cargo", "Analista financiero");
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

    private int distribuidorConTarjeta(String nit, String correo) throws Exception {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("nit", nit);
        cuerpo.put("razonSocial", "Comisiones " + nit);
        cuerpo.put("nombreContacto", "Camila Torres");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+576011234567");
        cuerpo.put("direccion", Map.of("lineaDireccion", "Calle 100 # 15-20", "ciudad", "Bogota",
                "region", "Cundinamarca", "codigoPostal", "110111", "codigoPais", "CO"));
        cuerpo.put("beneficiarioCheque", "Beneficiario Reservado SAS");
        cuerpo.put("tarjeta", Map.of("franquicia", "VISA", "numero", "4111111111111111",
                "nombreTitular", "COMISIONES SAS", "mesVencimiento", 12,
                "anioVencimiento", LocalDate.now(ZoneOffset.UTC).getYear() + 2));
        cuerpo.put("contrasenia", CONTRASENIA);
        String respuesta = mvc.perform(post("/api/distribuidores").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + administrador())
                        .content(json.writeValueAsString(cuerpo)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("id").asInt();
    }

    private int distribuidorConUnPagoAprobado(String nit, String correo, String documentoCliente,
                                              String correoCliente, String sitio) throws Exception {
        int idDistribuidor = distribuidorConTarjeta(nit, correo);
        int idCliente = registrarClienteNuevo(documentoCliente, correoCliente);
        asociar(idDistribuidor, idCliente);
        String tokenCliente = entrar(correoCliente, CONTRASENIA);
        mvc.perform(post("/api/sitios-web").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + tokenCliente)
                        .content(json.writeValueAsString(Map.of("nombre", sitio, "plataforma", "UNIX",
                                "idPaquete", 2, "idPlan", 2))))
                .andExpect(status().isCreated());
        return idDistribuidor;
    }

    @BeforeEach
    void preparar() throws Exception {
        if (tokenFinanciero != null) {
            return;
        }
        idUno = distribuidorConUnPagoAprobado("905100001", "uno@comision.co", "8700000001", "cliente.uno@comision.co",
                "comisionuno");
        idDos = distribuidorConUnPagoAprobado("905100002", "dos@comision.co", "8700000002", "cliente.dos@comision.co",
                "comisiondos");
        tokenUno = entrar("uno@comision.co", CONTRASENIA);
        tokenDos = entrar("dos@comision.co", CONTRASENIA);
        tokenFinanciero = financiero();
        mvc.perform(post("/api/cobros/ciclo?fecha=" + hoy()).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk());
        for (String token : new String[] {tokenUno, tokenDos}) {
            int idOrden = leer(token, "/api/ordenes-cobro").get(0).get("id").asInt();
            mvc.perform(post("/api/ordenes-cobro/" + idOrden + "/cobrar")
                            .header("Authorization", "Bearer " + tokenFinanciero))
                    .andExpect(status().isOk());
        }
        JsonNode respuesta = json.readTree(mvc.perform(post(CALCULAR + "?desde=" + hoy() + "&hasta=" + hoy())
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertTrue(respuesta.get("liquidacionesCalculadas").asInt() >= 2);
        assertEquals(hoy(), respuesta.get("desde").asText());
    }

    private JsonNode deDistribuidor(JsonNode lista, int idDistribuidor) {
        for (JsonNode liquidacion : lista) {
            if (liquidacion.get("idDistribuidor").asInt() == idDistribuidor) {
                return liquidacion;
            }
        }
        return null;
    }

    @Test
    void elFinancieroCalculaYConsultaLasLiquidacionesConBaseYComisionExactas() throws Exception {
        JsonNode lista = leer(tokenFinanciero, LIQUIDACIONES + "?estado=CALCULADA");
        JsonNode uno = deDistribuidor(lista, idUno);
        assertNotNull(uno);
        assertEquals("CALCULADA", uno.get("estado").asText());
        assertEquals("BASICO", uno.get("categoriaAplicada").asText());
        assertEquals(0, new BigDecimal("0.10").compareTo(uno.get("tasaAplicada").decimalValue()));
        assertEquals(0, new BigDecimal("139900.00").compareTo(uno.get("baseComision").decimalValue()));
        assertEquals(0, new BigDecimal("13990.00").compareTo(uno.get("valorComision").decimalValue()));
        assertEquals("COP", uno.get("moneda").asText());
        assertEquals(hoy(), uno.get("periodoInicio").asText());
        assertTrue(uno.get("numero").asText().matches("LQ-[0-9]{4}-[0-9]{4}"));
        assertEquals(0, leer(tokenFinanciero, LIQUIDACIONES + "?estado=APROBADA").size());
        assertTrue(leer(tokenFinanciero, LIQUIDACIONES).size() >= 2);
        assertEquals(1, leer(tokenFinanciero, LIQUIDACIONES + "?idDistribuidor=" + idDos).size());
    }

    @Test
    void repetirElCalculoDelMismoPeriodoNoDuplicaLiquidaciones() throws Exception {
        String cuerpo = mvc.perform(post(CALCULAR + "?desde=" + hoy() + "&hasta=" + hoy())
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertEquals(0, json.readTree(cuerpo).get("liquidacionesCalculadas").asInt());
        assertTrue(json.readTree(cuerpo).get("distribuidoresConPagos").asInt() >= 2);
        assertTrue(json.readTree(cuerpo).get("motivoSinCalculo").asText().contains("ya tienen una liquidación"));
        assertEquals(1, leer(tokenFinanciero, LIQUIDACIONES + "?idDistribuidor=" + idUno).size());
    }

    @Test
    void unPeriodoSinPagosAprobadosExplicaPorQueNoSeCalculoNada() throws Exception {
        String cuerpo = mvc.perform(post(CALCULAR + "?desde=2020-01-01&hasta=2020-01-31")
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode respuesta = json.readTree(cuerpo);
        assertEquals(0, respuesta.get("liquidacionesCalculadas").asInt());
        assertEquals(0, respuesta.get("distribuidoresConPagos").asInt());
        assertTrue(respuesta.get("motivoSinCalculo").asText().contains("pagos APROBADOS entre 2020-01-01 y 2020-01-31"));
    }

    @Test
    void elDistribuidorNoVeLasLiquidacionesCalculadasNiContabilizadas() throws Exception {
        assertEquals(0, leer(tokenUno, LIQUIDACIONES).size());
        assertEquals(0, leer(tokenUno, LIQUIDACIONES + "?idDistribuidor=" + idUno + "&estado=calculada").size());
        assertEquals(0, leer(tokenUno, LIQUIDACIONES + "?estado=CONTABILIZADA").size());
        assertEquals(0, leer(tokenDos, LIQUIDACIONES).size());
        assertEquals(1, leer(tokenFinanciero, LIQUIDACIONES + "?idDistribuidor=" + idUno).size());
    }

    @Test
    void consultarLasLiquidacionesDeOtroDistribuidorRespondeNoEncontrado() throws Exception {
        mvc.perform(get(LIQUIDACIONES + "?idDistribuidor=" + idDos).header("Authorization", "Bearer " + tokenUno))
                .andExpect(status().isNotFound());
        mvc.perform(get(LIQUIDACIONES + "?idDistribuidor=999999").header("Authorization", "Bearer " + tokenUno))
                .andExpect(status().isNotFound());
    }

    @Test
    void elDistribuidorNoPuedeDispararElCalculo() throws Exception {
        mvc.perform(post(CALCULAR + "?desde=2026-01-01&hasta=2026-01-31")
                        .header("Authorization", "Bearer " + tokenUno))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinSesionOSinPermisoSeRechaza() throws Exception {
        mvc.perform(post(CALCULAR + "?desde=2026-01-01&hasta=2026-01-31")).andExpect(status().isUnauthorized());
        mvc.perform(get(LIQUIDACIONES)).andExpect(status().isUnauthorized());
        mvc.perform(get(LIQUIDACIONES).header("Authorization", "Bearer falso")).andExpect(status().isUnauthorized());
        String administrador = administrador();
        mvc.perform(get(LIQUIDACIONES).header("Authorization", "Bearer " + administrador))
                .andExpect(status().isForbidden());
        mvc.perform(post(CALCULAR + "?desde=2026-01-01&hasta=2026-01-31")
                        .header("Authorization", "Bearer " + administrador))
                .andExpect(status().isForbidden());
        mvc.perform(get(LIQUIDACIONES).header("Authorization", "Bearer " + laura()))
                .andExpect(status().isForbidden());
    }

    @Test
    void validaElPeriodoYElEstado() throws Exception {
        mvc.perform(post(CALCULAR).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isBadRequest());
        mvc.perform(post(CALCULAR + "?desde=2026-01-01").header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isBadRequest());
        mvc.perform(post(CALCULAR + "?desde=01-01-2026&hasta=2026-01-31")
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isBadRequest());
        mvc.perform(post(CALCULAR + "?desde=2026-02-01&hasta=2026-01-31")
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isBadRequest());
        String hastaHoy = RelojPrueba.HOY_SIMULADO.toString();
        String manana = RelojPrueba.HOY_SIMULADO.plusDays(1).toString();
        for (String hasta : new String[] {hastaHoy, manana}) {
            mvc.perform(post(CALCULAR + "?desde=2026-01-01&hasta=" + hasta)
                            .header("Authorization", "Bearer " + tokenFinanciero))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post(CALCULAR + "?desde=2024-01-01&hasta=2025-01-01")
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isBadRequest());
        mvc.perform(post(CALCULAR + "?desde=2024-01-01&hasta=2024-12-31")
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk());
        mvc.perform(get(LIQUIDACIONES + "?estado=INEXISTENTE").header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isBadRequest());
    }
}
