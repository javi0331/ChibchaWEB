package co.edu.udistrital.chibchaweb.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertFalse;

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
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasregistro;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorClienteTest {

    private static final String RUTA = "/api/clientes/registro";
    private static final String CONTRASENIA = "Segura2026ok";
    private static final String NUMERO_TARJETA = "4111111111111111";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private Map<String, Object> datos(String documento, String correo) {
        Map<String, Object> direccion = new LinkedHashMap<>();
        direccion.put("lineaDireccion", "Carrera 7 # 40-62");
        direccion.put("ciudad", "Bogota");
        direccion.put("region", "Cundinamarca");
        direccion.put("codigoPostal", "110111");
        direccion.put("codigoPais", "CO");
        Map<String, Object> tarjeta = new LinkedHashMap<>();
        tarjeta.put("franquicia", "VISA");
        tarjeta.put("numero", NUMERO_TARJETA);
        tarjeta.put("nombreTitular", "NUEVA CLIENTE");
        tarjeta.put("mesVencimiento", 12);
        tarjeta.put("anioVencimiento", LocalDate.now(ZoneOffset.UTC).getYear() + 2);
        Map<String, Object> autorizacion = new LinkedHashMap<>();
        autorizacion.put("versionPolitica", "2026.1");
        autorizacion.put("aceptada", true);
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipoDocumento", "CC");
        cuerpo.put("numeroDocumento", documento);
        cuerpo.put("nombres", "Nueva");
        cuerpo.put("apellidos", "Cliente");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+573001112233");
        cuerpo.put("direccion", direccion);
        cuerpo.put("tarjeta", tarjeta);
        cuerpo.put("autorizacion", autorizacion);
        cuerpo.put("contrasenia", CONTRASENIA);
        return cuerpo;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> hijo(Map<String, Object> cuerpo, String clave) {
        return (Map<String, Object>) cuerpo.get(clave);
    }

    private org.springframework.test.web.servlet.ResultActions registrar(Map<String, Object> cuerpo) throws Exception {
        return mvc.perform(post(RUTA).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo)));
    }

    @Test
    void registraAlClienteSinSesionYSuCuentaPermiteIniciarSesion() throws Exception {
        MvcResult resultado = registrar(datos("5000000001", "Nueva.Uno@Correo.co"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombreUsuario").value("nueva.uno@correo.co"))
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.franquicia").value("VISA"))
                .andExpect(jsonPath("$.tarjeta").value("**** 1111"))
                .andReturn();
        String respuesta = resultado.getResponse().getContentAsString();
        assertFalse(respuesta.contains(NUMERO_TARJETA));
        assertFalse(respuesta.contains(CONTRASENIA));

        MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", "nueva.uno@correo.co", "contrasenia", CONTRASENIA))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.nombre").value("Nueva Cliente"))
                .andExpect(jsonPath("$.telefono").value("+573001112233"))
                .andReturn();
        String token = json.readTree(login.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/sitios-web/mios").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void otrasRutasDeLaApiSiguenExigiendoSesion() throws Exception {
        mvc.perform(get("/api/sitios-web/mios")).andExpect(status().isUnauthorized());
        mvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
    }

    @Test
    void rechazaDocumentoYaRegistrado() throws Exception {
        registrar(datos("5000000002", "dos@correo.co")).andExpect(status().isCreated());
        registrar(datos("5000000002", "dos.otro@correo.co"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un cliente con ese documento."));
    }

    @Test
    void rechazaCorreoYaRegistradoYNoDejaClienteHuerfano() throws Exception {
        registrar(datos("5000000003", "tres@correo.co")).andExpect(status().isCreated());
        registrar(datos("5000000004", "TRES@correo.co")).andExpect(status().isConflict());
        registrar(datos("5000000004", "cuatro@correo.co")).andExpect(status().isCreated());
    }

    @Test
    void rechazaDireccionInvalida() throws Exception {
        Map<String, Object> cuerpo = datos("5000000005", "cinco@correo.co");
        hijo(cuerpo, "direccion").put("codigoPostal", "12");
        registrar(cuerpo).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La dirección no es válida."));
    }

    @Test
    void rechazaTarjetaInvalida() throws Exception {
        Map<String, Object> cuerpo = datos("5000000006", "seis@correo.co");
        hijo(cuerpo, "tarjeta").put("numero", "4111111111111112");
        registrar(cuerpo).andExpect(status().isBadRequest());
        hijo(cuerpo, "tarjeta").put("numero", NUMERO_TARJETA);
        hijo(cuerpo, "tarjeta").put("franquicia", "AMEX");
        registrar(cuerpo).andExpect(status().isBadRequest());
    }

    @Test
    void rechazaContraseniaDebil() throws Exception {
        Map<String, Object> cuerpo = datos("5000000007", "siete@correo.co");
        cuerpo.put("contrasenia", "corta");
        registrar(cuerpo).andExpect(status().isBadRequest());
        cuerpo.put("contrasenia", "sinmayusculasni123456");
        registrar(cuerpo).andExpect(status().isBadRequest());
        registrar(datos("5000000007", "siete@correo.co")).andExpect(status().isCreated());
    }

    @Test
    void exigeAceptarLaPolitica() throws Exception {
        Map<String, Object> cuerpo = datos("5000000008", "ocho@correo.co");
        hijo(cuerpo, "autorizacion").put("aceptada", false);
        registrar(cuerpo).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Debes aceptar la política de tratamiento de datos."));
        cuerpo.remove("autorizacion");
        registrar(cuerpo).andExpect(status().isBadRequest());
    }

    @Test
    void rechazaDatosPersonalesMalFormados() throws Exception {
        Map<String, Object> cuerpo = datos("12", "nueve@correo.co");
        registrar(cuerpo).andExpect(status().isBadRequest());
        cuerpo = datos("5000000009", "sin-arroba");
        registrar(cuerpo).andExpect(status().isBadRequest());
        cuerpo = datos("5000000009", "nueve@correo.co");
        cuerpo.put("telefono", "3001112233");
        registrar(cuerpo).andExpect(status().isBadRequest());
    }

    @Test
    void elClienteSembradoSigueIniciandoSesion() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", "laura.gomez@correo.co", "contrasenia", "Chibcha2026*"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.nombre").value("Laura Gómez"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", "andres.mora@chibchaweb.com", "contrasenia", "Chibcha2026*"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"))
                .andExpect(jsonPath("$.nombre").value("Andrés Mora"));
    }
}
