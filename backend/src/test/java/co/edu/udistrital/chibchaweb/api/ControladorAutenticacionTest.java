package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod09.servicio.ExcepcionAutenticacion;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pruebasaccesoapi;DB_CLOSE_DELAY=-1",
        "chibchaweb.argon2.iteraciones=1",
        "chibchaweb.argon2.memoria-kb=64"})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorAutenticacionTest {

    private static final String CLIENTE = "laura.gomez@correo.co";
    private static final String ADMINISTRADOR = "andres.mora@chibchaweb.com";
    private static final String CONTRASENIA = "Chibcha2026*";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RequestMappingHandlerMapping mapeo;

    private ResultActions entrar(String correo, String contrasenia) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("correo", correo, "contrasenia", contrasenia))));
    }

    private String token(String correo) throws Exception {
        String cuerpo = entrar(correo, CONTRASENIA).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    private ResultActions con(MockHttpServletRequestBuilder peticion, String token) throws Exception {
        return mvc.perform(peticion.header("Authorization", "Bearer " + token));
    }

    @Test
    void todoFalloDeInicioDeSesionDevuelveLaMismaRespuestaGenerica() throws Exception {
        jdbc.update("insert into cuenta_usuario (nombre_usuario, hash_contrasenia, sal, estado, intentos_fallidos, id_titular_empleado) "
                + "values ('bloqueada@correo.co', 'x', 'bXk=', 'BLOQUEADA', 5, 90001)");
        jdbc.update("insert into cuenta_usuario (nombre_usuario, hash_contrasenia, sal, estado, intentos_fallidos, id_titular_empleado) "
                + "values ('inactiva@correo.co', 'x', 'bXk=', 'INACTIVA', 0, 90002)");
        String[][] casos = {
            {"noexiste@correo.co", CONTRASENIA},
            {CLIENTE, "equivocada"},
            {"bloqueada@correo.co", CONTRASENIA},
            {"inactiva@correo.co", CONTRASENIA}};
        String primera = null;
        for (String[] caso : casos) {
            String cuerpo = entrar(caso[0], caso[1]).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensaje").value(ExcepcionAutenticacion.CREDENCIALES_INCORRECTAS))
                    .andReturn().getResponse().getContentAsString();
            primera = primera == null ? cuerpo : primera;
            assertEquals(primera, cuerpo);
        }
    }

    @Test
    void elCicloDeBloqueoMuestraCredencialesInvalidasHastaElCuartoYElMensajeDeBloqueoDesdeElQuinto() throws Exception {
        jdbc.update("update cuenta_usuario set intentos_fallidos = 0, estado = 'ACTIVA', fecha_bloqueo = null where nombre_usuario = ?", CLIENTE);
        try {
            for (int i = 0; i < 4; i++) {
                entrar(CLIENTE, "equivocada").andExpect(status().isUnauthorized())
                        .andExpect(jsonPath("$.mensaje").value(ExcepcionAutenticacion.CREDENCIALES_INCORRECTAS));
            }
            assertEquals(1, jdbc.queryForObject("select count(*) from cuenta_usuario where nombre_usuario = ? and fecha_bloqueo is null",
                    Integer.class, CLIENTE));
            entrar(CLIENTE, "equivocada").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensaje").value(ExcepcionAutenticacion.CUENTA_BLOQUEADA));
            assertEquals("BLOQUEADA", jdbc.queryForObject("select estado from cuenta_usuario where nombre_usuario = ?", String.class, CLIENTE));
            assertEquals(1, jdbc.queryForObject("select count(*) from cuenta_usuario where nombre_usuario = ? and fecha_bloqueo is not null",
                    Integer.class, CLIENTE));
            entrar(CLIENTE, "equivocada").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensaje").value(ExcepcionAutenticacion.CUENTA_BLOQUEADA));
            entrar(CLIENTE, CONTRASENIA).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensaje").value(ExcepcionAutenticacion.CUENTA_BLOQUEADA));
        } finally {
            jdbc.update("update cuenta_usuario set intentos_fallidos = 0, estado = 'ACTIVA', fecha_bloqueo = null where nombre_usuario = ?", CLIENTE);
        }
    }

    @Test
    void laBaseGuardaElHashDelTokenYNuncaElTokenEntregado() throws Exception {
        String token = token(ADMINISTRADOR);
        String huella = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        assertEquals(1, jdbc.queryForObject("select count(*) from sesion where identificador = ?", Integer.class, huella));
        assertEquals(0, jdbc.queryForObject("select count(*) from sesion where identificador = ?", Integer.class, token));
        assertNotEquals(token, huella);
        con(get("/api/auth/sesion"), token).andExpect(status().isOk());
        con(get("/api/auth/sesion"), huella).andExpect(status().isUnauthorized());
    }

    @Test
    void cerrarSesionInvalidaElToken() throws Exception {
        String token = token(CLIENTE);
        con(post("/api/auth/logout"), token).andExpect(status().isNoContent());
        con(get("/api/auth/sesion"), token).andExpect(status().isUnauthorized());
        con(get("/api/registradores"), token).andExpect(status().isUnauthorized());
    }

    @Test
    void cerrarDosVecesDaLaMismaRespuestaQueUnTokenInexistente() throws Exception {
        String token = token(CLIENTE);
        con(post("/api/auth/logout"), token).andExpect(status().isNoContent());
        String repetido = con(post("/api/auth/logout"), token).andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String inexistente = con(post("/api/auth/logout"), "inventado").andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        assertEquals(inexistente, repetido);
    }

    @Test
    void cerrarMiSesionNoCierraLaDeOtroUsuarioNiLaOtraDelMismo() throws Exception {
        String propia = token(CLIENTE);
        String otraMisma = token(CLIENTE);
        String ajena = token(ADMINISTRADOR);
        con(post("/api/auth/logout"), propia).andExpect(status().isNoContent());
        con(get("/api/auth/sesion"), propia).andExpect(status().isUnauthorized());
        con(get("/api/auth/sesion"), otraMisma).andExpect(status().isOk());
        con(get("/api/auth/sesion"), ajena).andExpect(status().isOk());
    }

    @Test
    void cerrarSesionSinTokenRecibe401() throws Exception {
        mvc.perform(post("/api/auth/logout")).andExpect(status().isUnauthorized());
    }

    @Test
    void unaSesionVencidaRecibe401() throws Exception {
        String token = token(CLIENTE);
        jdbc.update("update sesion set vencimiento = dateadd('MINUTE', -5, current_timestamp) where cierre is null");
        con(get("/api/auth/sesion"), token).andExpect(status().isUnauthorized());
    }

    @Test
    void sinPermisoRecibe403YConPermisoPasa() throws Exception {
        String cliente = token(CLIENTE);
        String admin = token(ADMINISTRADOR);
        con(get("/api/registradores"), cliente).andExpect(status().isOk());
        con(get("/api/registradores"), admin).andExpect(status().isOk());
        con(post("/api/solicitudes-dominio/1/envio"), cliente).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value(InterceptorPermisos.MENSAJE_SIN_PERMISO));
        con(get("/api/clientes/mi-perfil"), admin).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value(InterceptorPermisos.MENSAJE_SIN_PERMISO));
        con(delete("/api/clientes/mi-perfil"), admin).andExpect(status().isForbidden());
        con(get("/api/clientes/mi-perfil"), cliente).andExpect(status().isOk());
        con(get("/api/solicitudes-dominio"), cliente).andExpect(status().isOk());
        con(get("/api/solicitudes-dominio"), admin).andExpect(status().isOk());
    }

    @Test
    void sinTokenOConTokenFalsoRecibe401() throws Exception {
        mvc.perform(get("/api/solicitudes-dominio")).andExpect(status().isUnauthorized());
        con(get("/api/solicitudes-dominio"), "inventado").andExpect(status().isUnauthorized());
        mvc.perform(get("/api/solicitudes-dominio").header("Authorization", "Basic abc")).andExpect(status().isUnauthorized());
    }

    @Test
    void cadaEndpointDeLaApiDeclaraSuAcceso() {
        int revisados = 0;
        for (Map.Entry<RequestMappingInfo, HandlerMethod> entrada : mapeo.getHandlerMethods().entrySet()) {
            HandlerMethod metodo = entrada.getValue();
            boolean esApi = metodo.getBeanType().isAnnotationPresent(RestController.class)
                    && metodo.getBeanType().getPackageName().equals("co.edu.udistrital.chibchaweb.api");
            if (!esApi) {
                continue;
            }
            revisados++;
            long declaraciones = List.of(Publico.class, SoloSesion.class, RequierePermiso.class).stream()
                    .filter(metodo::hasMethodAnnotation).count();
            assertEquals(1, declaraciones, "Acceso sin declarar o ambiguo en " + metodo);
        }
        assertTrue(revisados > 0);
        assertFalse(mapeo.getHandlerMethods().isEmpty());
    }
}
