package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:pruebascobro;DB_CLOSE_DELAY=-1", "prueba.reloj.dias=0"})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorCobroTest extends BaseApiSolicitudes {

    private static final String CICLO = "/api/cobros/ciclo";
    private static final String ORDENES = "/api/ordenes-cobro";

    private String hoy() {
        return LocalDate.now(ZoneOffset.UTC).toString();
    }

    private String financiero() throws Exception {
        String correo = "ana.finanzas@chibcha.co";
        try {
            return entrar(correo, CONTRASENIA);
        } catch (AssertionError e) {
            Map<String, Object> empleado = new LinkedHashMap<>();
            empleado.put("tipoDocumento", "CC");
            empleado.put("numeroDocumento", "6200000001");
            empleado.put("nombres", "Ana");
            empleado.put("apellidos", "Finanzas");
            empleado.put("correo", correo);
            empleado.put("telefono", "+573001112244");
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

    private int crearSitio(String token, String nombre) throws Exception {
        String cuerpo = mvc.perform(post("/api/sitios-web").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(json.writeValueAsString(Map.of("nombre", nombre, "plataforma", "UNIX",
                                "idPaquete", 2, "idPlan", 2))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("id").asInt();
    }

    private JsonNode ciclo(String token, String consulta) throws Exception {
        String cuerpo = mvc.perform(post(CICLO + consulta).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo);
    }

    @Test
    void generaOrdenesDirectasYConsolidadaYAislaPorPagador() throws Exception {
        String tokenFinanciero = financiero();
        while (ciclo(tokenFinanciero, "?fecha=" + hoy()).get("ordenesGeneradas").asInt() > 0) {
            continue;
        }
        int idDirecto = registrarClienteNuevo("8200000001", "directo@cobro.co");
        int idEnCarteraUno = registrarClienteNuevo("8200000002", "cartera.uno@cobro.co");
        int idEnCarteraDos = registrarClienteNuevo("8200000003", "cartera.dos@cobro.co");
        int idDistribuidor = crearDistribuidor("904000001", "distribuidor@cobro.co");
        asociar(idDistribuidor, idEnCarteraUno);
        asociar(idDistribuidor, idEnCarteraDos);
        String tokenDirecto = entrar("directo@cobro.co", CONTRASENIA);
        String tokenUno = entrar("cartera.uno@cobro.co", CONTRASENIA);
        String tokenDos = entrar("cartera.dos@cobro.co", CONTRASENIA);
        String tokenDistribuidor = entrar("distribuidor@cobro.co", CONTRASENIA);
        crearSitio(tokenDirecto, "tiendadirecta");
        crearSitio(tokenUno, "tiendauno");
        crearSitio(tokenDos, "tiendados");

        JsonNode primera = ciclo(tokenFinanciero, "?fecha=" + hoy());
        assertTrue(primera.get("ordenesGeneradas").asInt() >= 2);
        assertEquals(hoy(), primera.get("fecha").asText());
        assertEquals(0, ciclo(tokenFinanciero, "?fecha=" + hoy()).get("ordenesGeneradas").asInt());
        assertEquals(0, ciclo(tokenFinanciero, "").get("ordenesGeneradas").asInt());

        JsonNode propias = leer(tokenDirecto, ORDENES);
        assertEquals(1, propias.size());
        JsonNode directa = propias.get(0);
        assertEquals("PENDIENTE", directa.get("estado").asText());
        assertEquals(idDirecto, directa.get("idPagador").asInt());
        assertEquals(0, new BigDecimal("139900.00").compareTo(directa.get("total").decimalValue()));
        assertEquals(1, directa.get("lineas").size());
        assertTrue(directa.get("numero").asText().matches("OC-[0-9]{4}-[0-9]{6}"));

        JsonNode delDistribuidor = leer(tokenDistribuidor, ORDENES);
        assertEquals(1, delDistribuidor.size());
        JsonNode consolidada = delDistribuidor.get(0);
        assertEquals(idDistribuidor, consolidada.get("idPagador").asInt());
        assertEquals(2, consolidada.get("lineas").size());
        BigDecimal suma = BigDecimal.ZERO;
        for (JsonNode linea : consolidada.get("lineas")) {
            suma = suma.add(linea.get("valor").decimalValue());
        }
        assertEquals(0, suma.compareTo(consolidada.get("total").decimalValue()));
        assertEquals(0, new BigDecimal("279800.00").compareTo(consolidada.get("total").decimalValue()));

        assertEquals(0, leer(tokenUno, ORDENES).size());
        assertEquals(0, leer(tokenDos, ORDENES).size());
        mvc.perform(get(ORDENES + "/" + consolidada.get("id").asInt()).header("Authorization", "Bearer " + tokenUno))
                .andExpect(status().isNotFound());
        mvc.perform(get(ORDENES + "/" + consolidada.get("id").asInt())
                        .header("Authorization", "Bearer " + tokenDirecto))
                .andExpect(status().isNotFound());
        mvc.perform(get(ORDENES + "/" + directa.get("id").asInt()).header("Authorization", "Bearer " + tokenDistribuidor))
                .andExpect(status().isNotFound());
        mvc.perform(get(ORDENES + "/" + directa.get("id").asInt()).header("Authorization", "Bearer " + tokenDirecto))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value(directa.get("numero").asText()));
        assertEquals(0, leer(tokenDirecto, ORDENES + "?idPagador=" + idDistribuidor).size());

        JsonNode todas = leer(tokenFinanciero, ORDENES);
        assertTrue(todas.size() >= 4);
        assertEquals(1, leer(tokenFinanciero, ORDENES + "?idPagador=" + idDirecto).size());
        assertEquals(1, leer(tokenFinanciero, ORDENES + "?idPagador=" + idDistribuidor
                + "&desde=2020-01-01&hasta=2099-12-31").size());
        mvc.perform(get(ORDENES + "/" + consolidada.get("id").asInt())
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk());
        mvc.perform(get(ORDENES + "/999999").header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isNotFound());

        String cuerpo = mvc.perform(get(ORDENES + "/" + directa.get("id").asInt())
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andReturn().getResponse().getContentAsString();
        assertFalse(cuerpo.toLowerCase().contains("tarjeta"));
        assertFalse(cuerpo.contains("4111"));
    }

    @Test
    void losDisparosManualesRechazanUnaFechaPosteriorAHoy() throws Exception {
        String token = financiero();
        String manana = LocalDate.now(ZoneOffset.UTC).plusDays(1).toString();
        String enCuatroMeses = LocalDate.now(ZoneOffset.UTC).plusMonths(4).toString();
        for (String ruta : new String[] {CICLO, "/api/cobros/cobrar"}) {
            for (String fecha : new String[] {manana, enCuatroMeses}) {
                mvc.perform(post(ruta + "?fecha=" + fecha).header("Authorization", "Bearer " + token))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.mensaje").value("La fecha del disparo no puede ser posterior a hoy."));
            }
        }
        mvc.perform(post(CICLO + "?fecha=" + hoy()).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(post("/api/cobros/cobrar?fecha=2020-01-01").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void rechazaFechasInvalidas() throws Exception {
        String token = financiero();
        for (String consulta : new String[] {"?fecha=ayer", "?fecha=2026-13-40"}) {
            mvc.perform(post(CICLO + consulta).header("Authorization", "Bearer " + token))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(get(ORDENES + "?desde=2026-10-01").header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sinPermisoSeRespondeProhibido() throws Exception {
        String admin = administrador();
        String cliente = laura();
        for (String token : new String[] {admin, cliente}) {
            mvc.perform(post(CICLO).header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        }
        mvc.perform(get(ORDENES).header("Authorization", "Bearer " + admin)).andExpect(status().isForbidden());
        mvc.perform(get(ORDENES + "/1").header("Authorization", "Bearer " + admin)).andExpect(status().isForbidden());
        mvc.perform(get(ORDENES).header("Authorization", "Bearer " + cliente)).andExpect(status().isOk());
    }

    @Test
    void sinSesionSeRespondeNoAutorizado() throws Exception {
        mvc.perform(post(CICLO)).andExpect(status().isUnauthorized());
        mvc.perform(get(ORDENES)).andExpect(status().isUnauthorized());
        mvc.perform(get(ORDENES + "/1")).andExpect(status().isUnauthorized());
        mvc.perform(post(CICLO).header("Authorization", "Bearer falso")).andExpect(status().isUnauthorized());
    }

    @Test
    void verificarPagoRequiereCobrarYRespondeNoEncontradoSiNoExiste() throws Exception {
        String ruta = "/api/pagos/REF-INEXISTENTE/verificacion";
        mvc.perform(post(ruta)).andExpect(status().isUnauthorized());
        mvc.perform(post(ruta).header("Authorization", "Bearer " + laura())).andExpect(status().isForbidden());
        mvc.perform(post(ruta).header("Authorization", "Bearer " + administrador())).andExpect(status().isForbidden());
        mvc.perform(post(ruta).header("Authorization", "Bearer " + financiero())).andExpect(status().isNotFound());
    }
}
