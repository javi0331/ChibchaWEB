package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasenviosolicitud;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorEnvioSolicitudTest extends BaseApiSolicitudes {

    @Value("${chibchaweb.registrador.carpeta-salida}")
    private String carpetaSalida;

    private Path carpeta() {
        return Path.of(carpetaSalida).toAbsolutePath().normalize();
    }

    @Test
    void elEmpleadoEnviaLaSolicitudYElXmlQuedaEnLaCarpetaDeSalida() throws Exception {
        int id = registrarDeLaura("envio-feliz", ".co");
        String admin = administrador();
        String respuesta = mvc.perform(post(RUTA + "/" + id + "/envio").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENVIADA"))
                .andExpect(jsonPath("$.acuseRecibo").value(org.hamcrest.Matchers.startsWith("SIM-SD-")))
                .andExpect(jsonPath("$.fechaEnvio").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String numero = json.readTree(respuesta).get("numero").asText();
        Path archivo = carpeta().resolve(numero + ".xml");
        assertTrue(Files.exists(archivo));
        String xml = Files.readString(archivo, StandardCharsets.UTF_8);
        assertTrue(xml.contains("urn:chibchaweb:registrador:solicitud-dominio:1.0"));
        assertTrue(xml.contains("envio-feliz.co"));
        assertTrue(xml.contains("Calle 11 # 10-35"));
        assertFalse(xml.contains("Registro Andino"));
        assertEquals("ENVIADA", leer(admin, RUTA + "/" + id).get("estado").asText());
    }

    @Test
    void laSolicitudRegistradaApareceEnLaBandejaDeEnvioHastaEnviarse() throws Exception {
        int id = registrarDeLaura("bandeja-envio", ".co");
        String admin = administrador();
        assertTrue(ids(leer(admin, RUTA + "?estado=REGISTRADA")).contains(id));
        mvc.perform(post(RUTA + "/" + id + "/envio").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
        assertFalse(ids(leer(admin, RUTA + "?estado=REGISTRADA")).contains(id));
    }

    @Test
    void noSePuedeEnviarDosVecesLaMismaSolicitud() throws Exception {
        int id = registrarDeLaura("doble-envio", ".co");
        String admin = administrador();
        mvc.perform(post(RUTA + "/" + id + "/envio").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
        mvc.perform(post(RUTA + "/" + id + "/envio").header("Authorization", "Bearer " + admin))
                .andExpect(status().isConflict());
    }

    @Test
    void soloElPersonalConPermisoDeEnvioPuedeEnviar() throws Exception {
        int id = registrarDeLaura("sin-permiso-envio", ".co");
        mvc.perform(post(RUTA + "/" + id + "/envio")).andExpect(status().isUnauthorized());
        mvc.perform(post(RUTA + "/" + id + "/envio").header("Authorization", "Bearer " + laura()))
                .andExpect(status().isForbidden());
        mvc.perform(post(RUTA + "/" + id + "/envio")
                        .header("Authorization", "Bearer " + entrar("camila.torres@andinaweb.co", "Chibcha2026*")))
                .andExpect(status().isForbidden());
        assertEquals("REGISTRADA", leer(administrador(), RUTA + "/" + id).get("estado").asText());
    }

    @Test
    void enviarUnaSolicitudInexistenteDa404() throws Exception {
        mvc.perform(post(RUTA + "/99999/envio").header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isNotFound());
        mvc.perform(post(RUTA + "/abc/envio").header("Authorization", "Bearer " + administrador()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unNombreDeDominioConRutaSeRechazaAntesDeLlegarAlArchivo() throws Exception {
        String token = laura();
        registrar(token, datos(idSitioLaura(token), idRegistroAndino(token), "../../escape", ".co"))
                .andExpect(status().isBadRequest());
        registrar(token, datos(idSitioLaura(token), idRegistroAndino(token), "..\\escape", ".co"))
                .andExpect(status().isBadRequest());
    }
}
