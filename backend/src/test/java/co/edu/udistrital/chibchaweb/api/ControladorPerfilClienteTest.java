package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasperfil;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorPerfilClienteTest {

    private static final String RUTA = "/api/clientes/mi-perfil";
    private static final String CONTRASENIA = "Segura2026ok";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    private Map<String, Object> tarjeta(String numero) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("franquicia", "VISA");
        t.put("numero", numero);
        t.put("nombreTitular", "CLIENTE PRUEBA");
        t.put("mesVencimiento", 12);
        t.put("anioVencimiento", LocalDate.now(ZoneOffset.UTC).getYear() + 2);
        return t;
    }

    private Map<String, Object> direccion(String linea, String postal) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("lineaDireccion", linea);
        d.put("ciudad", "Bogota");
        d.put("region", "Cundinamarca");
        d.put("codigoPostal", postal);
        d.put("codigoPais", "CO");
        return d;
    }

    private String crearClienteYEntrar(String documento, String correo) throws Exception {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipoDocumento", "CC");
        cuerpo.put("numeroDocumento", documento);
        cuerpo.put("nombres", "Perfil");
        cuerpo.put("apellidos", "Prueba");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+573001112233");
        cuerpo.put("direccion", direccion("Carrera 7 # 40-62", "110111"));
        cuerpo.put("tarjeta", tarjeta("4111111111111111"));
        cuerpo.put("autorizacion", Map.of("versionPolitica", "2026.1", "aceptada", true));
        cuerpo.put("contrasenia", CONTRASENIA);
        mvc.perform(post("/api/clientes/registro").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cuerpo))).andExpect(status().isCreated());
        return entrar(correo, CONTRASENIA);
    }

    private String entrar(String correo, String contrasenia) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", correo, "contrasenia", contrasenia))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    private ResultActions con(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder peticion,
                              String token, Object cuerpo) throws Exception {
        peticion.header("Authorization", "Bearer " + token);
        if (cuerpo != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        }
        return mvc.perform(peticion);
    }

    @Test
    void consultaElPerfilConLaTarjetaEnmascarada() throws Exception {
        String token = crearClienteYEntrar("6000000001", "perfil.uno@correo.co");
        String respuesta = con(get(RUTA), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.nombres").value("Perfil"))
                .andExpect(jsonPath("$.correo").value("perfil.uno@correo.co"))
                .andExpect(jsonPath("$.direccion.ciudad").value("Bogota"))
                .andExpect(jsonPath("$.tarjetas.length()").value(1))
                .andExpect(jsonPath("$.tarjetas[0].numero").value("**** 1111"))
                .andExpect(jsonPath("$.tarjetas[0].franquicia").value("VISA"))
                .andReturn().getResponse().getContentAsString();
        assertFalse(respuesta.contains("4111111111111111"));
    }

    @Test
    void unNumeroCifradoIlegibleDevuelve500GenericoSinDetalle() throws Exception {
        String token = crearClienteYEntrar("6000000077", "perfil.ilegible@correo.co");
        jdbc.update("update medio_pago set numero = 'AES-256-GCM:clave-2026-01:AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA' "
                + "where id_titular = (select id_titular_contratante from cuenta_usuario where nombre_usuario = ?)", "perfil.ilegible@correo.co");
        String cuerpo = con(get(RUTA), token, null).andExpect(status().isInternalServerError())
                .andReturn().getResponse().getContentAsString();
        assertFalse(cuerpo.contains("descifrar"));
        assertFalse(cuerpo.contains("Exception"));
    }

    @Test
    void exigeSesion() throws Exception {
        mvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
        mvc.perform(put(RUTA + "/datos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unEmpleadoRecibe403() throws Exception {
        String token = entrar("andres.mora@chibchaweb.com", "Chibcha2026*");
        con(get(RUTA), token, null).andExpect(status().isForbidden());
        con(post(RUTA + "/tarjetas"), token, tarjeta("4111111111111111")).andExpect(status().isForbidden());
        con(delete(RUTA + "/tarjetas/1"), token, null).andExpect(status().isForbidden());
    }

    @Test
    void actualizaDatosYDireccion() throws Exception {
        String token = crearClienteYEntrar("6000000002", "perfil.dos@correo.co");
        con(put(RUTA + "/datos"), token, Map.of("nombres", "Nuevo Nombre", "apellidos", "Otro", "telefono", "+573009998877"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombres").value("Nuevo Nombre"))
                .andExpect(jsonPath("$.telefono").value("+573009998877"))
                .andExpect(jsonPath("$.correo").value("perfil.dos@correo.co"));
        con(put(RUTA + "/direccion"), token, direccion("Calle 100 # 15-20", "110221")).andExpect(status().isOk())
                .andExpect(jsonPath("$.direccion.lineaDireccion").value("Calle 100 # 15-20"));
        con(get(RUTA), token, null).andExpect(jsonPath("$.nombres").value("Nuevo Nombre"))
                .andExpect(jsonPath("$.direccion.codigoPostal").value("110221"));
    }

    @Test
    void rechazaDatosYDireccionInvalidos() throws Exception {
        String token = crearClienteYEntrar("6000000003", "perfil.tres@correo.co");
        con(put(RUTA + "/datos"), token, Map.of("nombres", "", "telefono", "+573009998877"))
                .andExpect(status().isBadRequest());
        con(put(RUTA + "/datos"), token, Map.of("nombres", "Ok", "telefono", "3009998877"))
                .andExpect(status().isBadRequest());
        con(put(RUTA + "/direccion"), token, direccion("Calle", "12")).andExpect(status().isBadRequest());
        con(get(RUTA), token, null).andExpect(jsonPath("$.direccion.lineaDireccion").value("Carrera 7 # 40-62"));
    }

    @Test
    void agregaYRetiraTarjetasSinDejarElPerfilSinMedioDePago() throws Exception {
        String token = crearClienteYEntrar("6000000004", "perfil.cuatro@correo.co");
        con(post(RUTA + "/tarjetas"), token, tarjeta("4111111111111112")).andExpect(status().isBadRequest());
        String respuesta = con(post(RUTA + "/tarjetas"), token, tarjeta("4012888888881881"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tarjetas.length()").value(2))
                .andExpect(jsonPath("$.tarjetas[1].numero").value("**** 1881"))
                .andReturn().getResponse().getContentAsString();
        assertFalse(respuesta.contains("4012888888881881"));
        JsonNode tarjetas = json.readTree(respuesta).get("tarjetas");
        int primera = tarjetas.get(0).get("id").asInt();
        int segunda = tarjetas.get(1).get("id").asInt();
        con(delete(RUTA + "/tarjetas/" + primera), token, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.tarjetas.length()").value(1))
                .andExpect(jsonPath("$.tarjetas[0].id").value(segunda));
        con(delete(RUTA + "/tarjetas/" + segunda), token, null).andExpect(status().isConflict());
        con(delete(RUTA + "/tarjetas/999999"), token, null).andExpect(status().isNotFound());
    }

    @Test
    void unClienteNoTocaElPerfilNiLasTarjetasDeOtro() throws Exception {
        String tokenA = crearClienteYEntrar("6000000005", "perfil.cinco@correo.co");
        String tokenB = crearClienteYEntrar("6000000006", "perfil.seis@correo.co");
        String idTarjetaB = json.readTree(con(get(RUTA), tokenB, null).andReturn().getResponse().getContentAsString())
                .get("tarjetas").get(0).get("id").asText();
        Map<String, Object> intruso = new LinkedHashMap<>(Map.of("nombres", "Hackeado", "telefono", "+573000000000"));
        intruso.put("id", 1);
        intruso.put("idCliente", 1);
        con(put(RUTA + "/datos"), tokenA, intruso).andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroDocumento").value("6000000005"));
        con(get(RUTA), tokenB, null).andExpect(jsonPath("$.nombres").value("Perfil"))
                .andExpect(jsonPath("$.telefono").value("+573001112233"));
        con(delete(RUTA + "/tarjetas/" + idTarjetaB), tokenA, null).andExpect(status().isNotFound());
        con(get(RUTA), tokenB, null).andExpect(jsonPath("$.tarjetas.length()").value(1));
    }
}
