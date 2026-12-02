package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasdistribuidor;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorDistribuidorTest {

    private static final String RUTA = "/api/distribuidores";
    private static final String CONTRASENIA = "Inicial2026ok";
    private static final String NUMERO_TARJETA = "4111111111111111";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    private String entrar(String correo, String contrasenia) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", correo, "contrasenia", contrasenia))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    private String administrador() throws Exception {
        return entrar("andres.mora@chibchaweb.com", "Chibcha2026*");
    }

    private Map<String, Object> datos(String nit, String correo) {
        Map<String, Object> direccion = new LinkedHashMap<>();
        direccion.put("lineaDireccion", "Calle 100 # 15-20");
        direccion.put("ciudad", "Bogota");
        direccion.put("region", "Cundinamarca");
        direccion.put("codigoPostal", "110111");
        direccion.put("codigoPais", "CO");
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("nit", nit);
        cuerpo.put("razonSocial", "Distribuciones " + nit);
        cuerpo.put("nombreContacto", "Camila Torres");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+576011234567");
        cuerpo.put("direccion", direccion);
        cuerpo.put("beneficiarioCheque", "Distribuciones SAS");
        cuerpo.put("contrasenia", CONTRASENIA);
        return cuerpo;
    }

    private ResultActions enviar(String token, Map<String, Object> cuerpo) throws Exception {
        var peticion = post(RUTA).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    @Test
    void elEmpleadoCreaUnDistribuidorBasicoYEstePuedeEntrar() throws Exception {
        String respuesta = enviar(administrador(), datos("901000001-1", "Uno@Distrib.co"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.categoria").value("BASICO"))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.nombreUsuario").value("uno@distrib.co"))
                .andExpect(jsonPath("$.rol").value("DISTRIBUIDOR"))
                .andReturn().getResponse().getContentAsString();
        assertFalse(respuesta.contains(CONTRASENIA));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", "uno@distrib.co",
                                "contrasenia", CONTRASENIA))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("DISTRIBUIDOR"));
    }

    @Test
    void unEmpleadoSinSerAdministradorTambienCreaDistribuidores() throws Exception {
        Map<String, Object> empleado = new LinkedHashMap<>();
        empleado.put("tipoDocumento", "CC");
        empleado.put("numeroDocumento", "6100000001");
        empleado.put("nombres", "Pablo");
        empleado.put("apellidos", "Rios");
        empleado.put("correo", "pablo.rios@chibcha.co");
        empleado.put("telefono", "+573001112233");
        empleado.put("cargo", "Ejecutivo comercial");
        empleado.put("area", "Comercial");
        empleado.put("fechaIngreso", "2026-03-01");
        empleado.put("contrasenia", CONTRASENIA);
        mvc.perform(post("/api/empleados").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + administrador())
                        .content(json.writeValueAsString(empleado)))
                .andExpect(status().isCreated());
        enviar(entrar("pablo.rios@chibcha.co", CONTRASENIA), datos("901000009", "nueve@distrib.co"))
                .andExpect(status().isCreated());
    }

    @Test
    void aceptaUnaTarjetaOpcionalYNoLaDevuelve() throws Exception {
        Map<String, Object> cuerpo = datos("901000002", "dos@distrib.co");
        cuerpo.put("tarjeta", Map.of("franquicia", "visa", "numero", NUMERO_TARJETA, "nombreTitular", "DISTRIBUCIONES",
                "mesVencimiento", 12, "anioVencimiento", LocalDate.now(ZoneOffset.UTC).getYear() + 2));
        String respuesta = enviar(administrador(), cuerpo).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        assertFalse(respuesta.contains(NUMERO_TARJETA));
        Map<String, Object> invalida = datos("901000003", "tres@distrib.co");
        invalida.put("tarjeta", Map.of("franquicia", "VISA", "numero", "4111111111111112", "nombreTitular", "X",
                "mesVencimiento", 12, "anioVencimiento", LocalDate.now(ZoneOffset.UTC).getYear() + 2));
        enviar(administrador(), invalida).andExpect(status().isBadRequest());
        enviar(administrador(), datos("901000003", "tres@distrib.co")).andExpect(status().isCreated());
    }

    @Test
    void rechazaNitYCorreoRepetidosSinDejarHuerfanos() throws Exception {
        String admin = administrador();
        enviar(admin, datos("901000004", "cuatro@distrib.co")).andExpect(status().isCreated());
        enviar(admin, datos("901000004", "cuatro.otro@distrib.co")).andExpect(status().isConflict());
        enviar(admin, datos("901000005", "CUATRO@distrib.co")).andExpect(status().isConflict());
        enviar(admin, datos("901000005", "cinco@distrib.co")).andExpect(status().isCreated());
    }

    @Test
    void validaLosDatosDeEntrada() throws Exception {
        String admin = administrador();
        Map<String, Object> cuerpo = datos("abc", "seis@distrib.co");
        enviar(admin, cuerpo).andExpect(status().isBadRequest());
        cuerpo = datos("901000006", "seis@distrib.co");
        cuerpo.put("razonSocial", "x".repeat(121));
        enviar(admin, cuerpo).andExpect(status().isBadRequest());
        cuerpo = datos("901000006", "seis@distrib.co");
        cuerpo.put("contrasenia", "corta");
        enviar(admin, cuerpo).andExpect(status().isBadRequest());
        cuerpo = datos("901000006", "seis@distrib.co");
        ((Map<String, Object>) cuerpo.get("direccion")).put("codigoPostal", "12");
        enviar(admin, cuerpo).andExpect(status().isBadRequest());
        enviar(admin, datos("901000006", "seis@distrib.co")).andExpect(status().isCreated());
    }

    @Test
    void soloQuienTienePermisoCreaDistribuidores() throws Exception {
        enviar(null, datos("901000007", "siete@distrib.co")).andExpect(status().isUnauthorized());
        enviar(entrar("laura.gomez@correo.co", "Chibcha2026*"), datos("901000007", "siete@distrib.co"))
                .andExpect(status().isForbidden());
        enviar(administrador(), datos("901000008", "ocho@distrib.co")).andExpect(status().isCreated());
        enviar(entrar("ocho@distrib.co", CONTRASENIA), datos("901000007", "siete@distrib.co"))
                .andExpect(status().isForbidden());
    }
}
