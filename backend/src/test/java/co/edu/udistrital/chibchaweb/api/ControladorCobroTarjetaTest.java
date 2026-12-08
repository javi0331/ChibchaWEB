package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebascobrotarjetaapi;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class ControladorCobroTarjetaTest extends BaseApiSolicitudes {

    private static final String APROBADA = "4111111111111111";
    private static final String FONDOS_INSUFICIENTES = "4000000000000002";
    private static final String EN_VERIFICACION = "4000000000069999";

    private String hoy() {
        return LocalDate.now(ZoneOffset.UTC).toString();
    }

    private String financiero() throws Exception {
        String correo = "carlos.cobros@chibcha.co";
        try {
            return entrar(correo, CONTRASENIA);
        } catch (AssertionError e) {
            Map<String, Object> empleado = new LinkedHashMap<>();
            empleado.put("tipoDocumento", "CC");
            empleado.put("numeroDocumento", "6200000077");
            empleado.put("nombres", "Carlos");
            empleado.put("apellidos", "Cobros");
            empleado.put("correo", correo);
            empleado.put("telefono", "+573001112255");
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

    private String clienteConTarjeta(String documento, String correo, String numeroTarjeta) throws Exception {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipoDocumento", "CC");
        cuerpo.put("numeroDocumento", documento);
        cuerpo.put("nombres", "Cliente");
        cuerpo.put("apellidos", "Tarjeta");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+573001112233");
        cuerpo.put("direccion", Map.of("lineaDireccion", "Carrera 7 # 40-62", "ciudad", "Bogota",
                "region", "Cundinamarca", "codigoPostal", "110111", "codigoPais", "CO"));
        cuerpo.put("tarjeta", Map.of("franquicia", "VISA", "numero", numeroTarjeta, "nombreTitular", "CLIENTE TARJETA",
                "mesVencimiento", 12, "anioVencimiento", LocalDate.now(ZoneOffset.UTC).getYear() + 2));
        cuerpo.put("autorizacion", Map.of("versionPolitica", "2026.1", "aceptada", true));
        cuerpo.put("contrasenia", CONTRASENIA);
        mvc.perform(post("/api/clientes/registro").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(cuerpo)))
                .andExpect(status().isCreated());
        String token = entrar(correo, CONTRASENIA);
        mvc.perform(post("/api/sitios-web").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(json.writeValueAsString(Map.of("nombre", "sitio" + documento, "plataforma", "UNIX",
                                "idPaquete", 2, "idPlan", 2))))
                .andExpect(status().isCreated());
        return token;
    }

    private int idOrden(String token) throws Exception {
        return leer(token, "/api/ordenes-cobro").get(0).get("id").asInt();
    }

    private void generarCiclo(String tokenFinanciero) throws Exception {
        mvc.perform(post("/api/cobros/ciclo?fecha=" + hoy()).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk());
    }

    private JsonNode cobrarUna(String token, int idOrden) throws Exception {
        String cuerpo = mvc.perform(post("/api/ordenes-cobro/" + idOrden + "/cobrar")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertSinDatosDeTarjeta(cuerpo);
        return json.readTree(cuerpo);
    }

    private static void assertSinDatosDeTarjeta(String texto) {
        for (String numero : new String[] {APROBADA, FONDOS_INSUFICIENTES, EN_VERIFICACION}) {
            assertFalse(texto.contains(numero));
        }
        assertFalse(texto.toLowerCase().contains("cvv"));
    }

    private String estadoDeLaOrden(String token) throws Exception {
        return leer(token, "/api/ordenes-cobro").get(0).get("estado").asText();
    }

    @Test
    void cobraUnaOrdenAprobadaYOtraRechazadaConElMedioEnmascarado(CapturedOutput salida) throws Exception {
        String aprobado = clienteConTarjeta("8300000001", "aprobado@cobrar.co", APROBADA);
        String rechazado = clienteConTarjeta("8300000002", "rechazado@cobrar.co", FONDOS_INSUFICIENTES);
        String financiero = financiero();
        generarCiclo(financiero);
        int idAprobada = idOrden(aprobado);
        int idRechazada = idOrden(rechazado);

        JsonNode pagoAprobado = cobrarUna(financiero, idAprobada);
        assertEquals("APROBADO", pagoAprobado.get("estado").asText());
        assertEquals("VISA **** 1111", pagoAprobado.get("medioPago").asText());
        assertTrue(pagoAprobado.get("numeroComprobante").asText().startsWith("CP-"));
        assertTrue(pagoAprobado.get("referencia").asText().startsWith("PG-"));
        mvc.perform(get("/api/ordenes-cobro/" + idAprobada).header("Authorization", "Bearer " + aprobado))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("PAGADA"));

        JsonNode pagoRechazado = cobrarUna(financiero, idRechazada);
        assertEquals("RECHAZADO", pagoRechazado.get("estado").asText());
        assertEquals("VISA **** 0002", pagoRechazado.get("medioPago").asText());
        assertEquals("51", pagoRechazado.get("codigoRespuesta").asText());
        mvc.perform(get("/api/ordenes-cobro/" + idRechazada).header("Authorization", "Bearer " + rechazado))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("PENDIENTE"));
        JsonNode otroIntento = cobrarUna(financiero, idRechazada);
        assertNotEquals(pagoRechazado.get("referencia").asText(), otroIntento.get("referencia").asText());

        mvc.perform(post("/api/ordenes-cobro/" + idAprobada + "/cobrar").header("Authorization", "Bearer " + financiero))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/ordenes-cobro/987654/cobrar").header("Authorization", "Bearer " + financiero))
                .andExpect(status().isNotFound());
        assertSinDatosDeTarjeta(salida.getAll());
    }

    @Test
    void elCargoEnVerificacionSeResuelveConLaVerificacionDelPago() throws Exception {
        String cliente = clienteConTarjeta("8300000003", "verificacion@cobrar.co", EN_VERIFICACION);
        String financiero = financiero();
        generarCiclo(financiero);
        int id = idOrden(cliente);

        JsonNode primero = cobrarUna(financiero, id);
        assertEquals("EN_VERIFICACION", primero.get("estado").asText());
        assertEquals(primero.get("referencia").asText(), cobrarUna(financiero, id).get("referencia").asText());
        String ruta = "/api/pagos/" + primero.get("referencia").asText() + "/verificacion";
        mvc.perform(post(ruta).header("Authorization", "Bearer " + financiero)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_VERIFICACION"));
        mvc.perform(post(ruta).header("Authorization", "Bearer " + financiero)).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADO"));
        mvc.perform(get("/api/ordenes-cobro/" + id).header("Authorization", "Bearer " + cliente))
                .andExpect(jsonPath("$.estado").value("PAGADA"));
    }

    @Test
    void elDisparoManualCobraLasPendientesYCuentaSoloLasPagadas() throws Exception {
        String uno = clienteConTarjeta("8300000004", "lote.uno@cobrar.co", APROBADA);
        String dos = clienteConTarjeta("8300000005", "lote.dos@cobrar.co", APROBADA);
        String tres = clienteConTarjeta("8300000006", "lote.tres@cobrar.co", FONDOS_INSUFICIENTES);
        String financiero = financiero();
        generarCiclo(financiero);

        String cuerpo = mvc.perform(post("/api/cobros/cobrar?fecha=" + hoy())
                        .header("Authorization", "Bearer " + financiero))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode respuesta = json.readTree(cuerpo);
        assertEquals(hoy(), respuesta.get("fecha").asText());
        assertTrue(respuesta.get("ordenesPagadas").asInt() >= 2);
        assertSinDatosDeTarjeta(cuerpo);
        assertEquals("PAGADA", estadoDeLaOrden(uno));
        assertEquals("PAGADA", estadoDeLaOrden(dos));
        assertEquals("PENDIENTE", estadoDeLaOrden(tres));
        JsonNode aprobadoUno = null;
        JsonNode rechazadoTres = null;
        for (JsonNode resultado : respuesta.get("resultados")) {
            if (resultado.get("estado").asText().equals("APROBADO") && aprobadoUno == null) {
                aprobadoUno = resultado;
            }
            if (resultado.get("estado").asText().equals("RECHAZADO")) {
                rechazadoTres = resultado;
            }
        }
        assertTrue(aprobadoUno != null && aprobadoUno.get("numeroComprobante").asText().startsWith("CP-"));
        assertTrue(aprobadoUno.get("numeroOrden").asText().startsWith("OC-"));
        assertTrue(aprobadoUno.get("motivo").isNull());
        assertTrue(rechazadoTres != null && rechazadoTres.get("numeroComprobante").isNull());
        assertTrue(rechazadoTres.get("motivo").asText().contains("Fondos insuficientes"));
        assertTrue(respuesta.get("resultados").size() >= 3);
        String pagos = mvc.perform(get("/api/cobros/pagos?estado=RECHAZADO&desde=2020-01-01&hasta=2099-12-31")
                        .header("Authorization", "Bearer " + financiero))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for (JsonNode pago : json.readTree(pagos)) {
            assertEquals("RECHAZADO", pago.get("estado").asText());
        }
        assertTrue(json.readTree(pagos).size() >= 1);
        mvc.perform(get("/api/cobros/pagos?estado=XYZ").header("Authorization", "Bearer " + financiero))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/cobros/pagos").header("Authorization", "Bearer " + tres))
                .andExpect(status().isForbidden());
        assertSinDatosDeTarjeta(pagos);

        JsonNode segunda = json.readTree(mvc.perform(post("/api/cobros/cobrar")
                        .header("Authorization", "Bearer " + financiero))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(0, segunda.get("ordenesPagadas").asInt());
        assertEquals("PAGADA", estadoDeLaOrden(uno));
    }

    @Test
    void sinSesionOSinPermisoNoSeCobra() throws Exception {
        String admin = administrador();
        String cliente = laura();
        for (String ruta : new String[] {"/api/cobros/cobrar", "/api/ordenes-cobro/1/cobrar"}) {
            mvc.perform(post(ruta)).andExpect(status().isUnauthorized());
            mvc.perform(post(ruta).header("Authorization", "Bearer falso")).andExpect(status().isUnauthorized());
            mvc.perform(post(ruta).header("Authorization", "Bearer " + admin)).andExpect(status().isForbidden());
            mvc.perform(post(ruta).header("Authorization", "Bearer " + cliente)).andExpect(status().isForbidden());
        }
    }

    @Test
    void rechazaFechasInvalidasEnElDisparoManual() throws Exception {
        String financiero = financiero();
        for (String consulta : new String[] {"?fecha=ayer", "?fecha=2026-13-40"}) {
            mvc.perform(post("/api/cobros/cobrar" + consulta).header("Authorization", "Bearer " + financiero))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void unClienteNoVeLasOrdenesDeOtroNiLosDatosDeSuTarjeta() throws Exception {
        String uno = clienteConTarjeta("8300000007", "aislado.uno@cobrar.co", APROBADA);
        String dos = clienteConTarjeta("8300000008", "aislado.dos@cobrar.co", APROBADA);
        String financiero = financiero();
        generarCiclo(financiero);
        int idUno = idOrden(uno);
        cobrarUna(financiero, idUno);

        mvc.perform(get("/api/ordenes-cobro/" + idUno).header("Authorization", "Bearer " + dos))
                .andExpect(status().isNotFound());
        String cuerpo = mvc.perform(get("/api/ordenes-cobro/" + idUno).header("Authorization", "Bearer " + uno))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertSinDatosDeTarjeta(cuerpo);
        assertEquals(1, leer(dos, "/api/ordenes-cobro").size());
    }
}
