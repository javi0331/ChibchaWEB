package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pruebasrecuperacionapi;DB_CLOSE_DELAY=-1",
        "chibchaweb.argon2.iteraciones=1",
        "chibchaweb.argon2.memoria-kb=64"})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorRecuperacionTest {

    private static final String CONTRASENIA = "Segura2026ok";
    private static final String NUEVA = "Renovada2027ok";
    private static final String GENERICO = "El enlace es inválido o venció. Solicita uno nuevo.";
    private static final AtomicInteger CONSECUTIVO = new AtomicInteger(90000);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private ServicioControlAcceso controlAcceso;

    @Autowired
    private JdbcTemplate jdbc;

    private String crear() {
        int n = CONSECUTIVO.incrementAndGet();
        String correo = "api" + n + "@correo.co";
        controlAcceso.crearCuenta(n, TipoTitular.CONTRATANTE, correo, CONTRASENIA, "CLIENTE");
        return correo;
    }

    private ResultActions enviar(String ruta, Map<String, Object> cuerpo) throws Exception {
        return mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo)));
    }

    private ResultActions login(String correo, String contrasenia) throws Exception {
        return enviar("/api/auth/login", Map.of("correo", correo, "contrasenia", contrasenia));
    }

    private String tokenDe(String correo) throws Exception {
        String cuerpo = enviar("/api/auth/recuperacion", Map.of("nombreUsuario", correo))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String enlace = json.readTree(cuerpo).get("enlace").asText();
        return enlace.substring(enlace.indexOf("#token=") + "#token=".length());
    }

    @Test
    void flujoCompletoSinSesionBloqueoSolicitudRestablecimientoYLogin() throws Exception {
        String correo = crear();
        for (int i = 0; i < 5; i++) {
            login(correo, "equivocada").andExpect(status().isUnauthorized());
        }
        login(correo, CONTRASENIA).andExpect(status().isUnauthorized());
        String token = tokenDe(correo);
        enviar("/api/auth/restablecer", Map.of("token", token, "nuevaContrasenia", NUEVA))
                .andExpect(status().isNoContent());
        login(correo, NUEVA).andExpect(status().isOk()).andExpect(jsonPath("$.token").exists());
        login(correo, CONTRASENIA).andExpect(status().isUnauthorized());
    }

    @Test
    void laSolicitudRespondeSiempre200ConLaMismaFormaYUnEnlaceSenueloSiLaCuentaNoExiste() throws Exception {
        String correo = crear();
        JsonNode existente = json.readTree(enviar("/api/auth/recuperacion", Map.of("nombreUsuario", correo))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        JsonNode inexistente = json.readTree(enviar("/api/auth/recuperacion", Map.of("nombreUsuario", "nadie@correo.co"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(existente.get("mensaje").asText(), inexistente.get("mensaje").asText());
        assertTrue(existente.hasNonNull("enlace"));
        assertTrue(inexistente.hasNonNull("enlace"));
        assertEquals(existente.size(), inexistente.size());
        assertEquals(existente.get("enlace").asText().length(), inexistente.get("enlace").asText().length());
        String falso = inexistente.get("enlace").asText();
        String tokenFalso = falso.substring(falso.indexOf("#token=") + "#token=".length());
        enviar("/api/auth/restablecer", Map.of("token", tokenFalso, "nuevaContrasenia", NUEVA))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensaje").value(GENERICO));
        JsonNode enEnfriamiento = json.readTree(enviar("/api/auth/recuperacion", Map.of("nombreUsuario", correo))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertTrue(enEnfriamiento.hasNonNull("enlace"));
        assertFalse(enEnfriamiento.get("enlace").asText().equals(existente.get("enlace").asText()));
    }

    @Test
    void elRestablecimientoRechazaTokenInventadoReusadoOVencidoConMensajeGenerico() throws Exception {
        String correo = crear();
        enviar("/api/auth/restablecer", Map.of("token", "inventado", "nuevaContrasenia", NUEVA))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensaje").value(GENERICO));
        String token = tokenDe(correo);
        enviar("/api/auth/restablecer", Map.of("token", token, "nuevaContrasenia", NUEVA)).andExpect(status().isNoContent());
        enviar("/api/auth/restablecer", Map.of("token", token, "nuevaContrasenia", "Otra2028claveok"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensaje").value(GENERICO));
        String vencido = tokenDe(correo);
        jdbc.update("update token_recuperacion set fecha_expiracion = dateadd('MINUTE', -1, current_timestamp) "
                + "where id_cuenta = (select id from cuenta_usuario where nombre_usuario = ?)", correo);
        enviar("/api/auth/restablecer", Map.of("token", vencido, "nuevaContrasenia", "Otra2028claveok"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensaje").value(GENERICO));
        login(correo, NUEVA).andExpect(status().isOk());
    }

    @Test
    void laNuevaContraseniaDebeCumplirLaPoliticaYElCuerpoSeValida() throws Exception {
        String correo = crear();
        String token = tokenDe(correo);
        enviar("/api/auth/restablecer", Map.of("token", token, "nuevaContrasenia", "corta"))
                .andExpect(status().isBadRequest());
        enviar("/api/auth/restablecer", Map.of("token", "", "nuevaContrasenia", NUEVA))
                .andExpect(status().isBadRequest());
        enviar("/api/auth/recuperacion", Map.of("nombreUsuario", " ")).andExpect(status().isBadRequest());
        login(correo, CONTRASENIA).andExpect(status().isOk());
    }

    @Test
    void restablecerCierraLasSesionesAbiertas() throws Exception {
        String correo = crear();
        String sesion = json.readTree(login(correo, CONTRASENIA).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/auth/sesion").header("Authorization", "Bearer " + sesion)).andExpect(status().isOk());
        enviar("/api/auth/restablecer", Map.of("token", tokenDe(correo), "nuevaContrasenia", NUEVA))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/sesion").header("Authorization", "Bearer " + sesion))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void losDosEndpointsSonPublicosYElRestoSigueExigiendoSesion() throws Exception {
        enviar("/api/auth/recuperacion", Map.of("nombreUsuario", "nadie@correo.co")).andExpect(status().isOk());
        enviar("/api/auth/restablecer", Map.of("token", "x", "nuevaContrasenia", NUEVA)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/auth/sesion")).andExpect(status().isUnauthorized());
    }
}
