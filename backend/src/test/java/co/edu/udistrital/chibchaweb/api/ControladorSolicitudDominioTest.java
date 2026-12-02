package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebassolicitudregistro;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorSolicitudDominioTest extends BaseApiSolicitudes {

    @Test
    void elClienteRegistraLaSolicitudRegistradaConSuTitular() throws Exception {
        String token = laura();
        Map<String, Object> cuerpo = datos(idSitioLaura(token), idRegistroAndino(token), "Mi-Tienda", ".CO");
        cuerpo.put("contactos", List.of(Map.of("tipo", "TECNICO", "nombre", "Ana Perez", "correo", "ana@correo.co",
                "telefono", "+573009998877")));
        String respuesta = registrar(token, cuerpo)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("REGISTRADA"))
                .andExpect(jsonPath("$.nombreDominio").value("mi-tienda.co"))
                .andExpect(jsonPath("$.numero").value(org.hamcrest.Matchers.matchesPattern("SD-\\d{4}-\\d{6}")))
                .andExpect(jsonPath("$.contactos.length()").value(2))
                .andExpect(jsonPath("$.contactos[0].tipo").value("TITULAR"))
                .andExpect(jsonPath("$.contactos[0].telefono").value("+573001234567"))
                .andReturn().getResponse().getContentAsString();
        assertTrue(respuesta.contains("ana@correo.co"));
    }

    @Test
    void elClienteNoPuedeRegistrarEnNombreDeOtroAunqueEnvieSuId() throws Exception {
        String token = laura();
        Map<String, Object> cuerpo = datos(idSitioLaura(token), idRegistroAndino(token), "propia-tienda", ".co");
        cuerpo.put("idCliente", 99999);
        registrar(token, cuerpo).andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSolicitante").value(idLaura(token)));
    }

    @Test
    void elEmpleadoRegistraEnNombreDeUnClienteYDebeIndicarlo() throws Exception {
        String tokenLaura = laura();
        int idLaura = idLaura(tokenLaura);
        Map<String, Object> cuerpo = datos(idSitioLaura(tokenLaura), idRegistroAndino(tokenLaura), "por-empleado", ".co");
        String admin = administrador();
        registrar(admin, cuerpo).andExpect(status().isBadRequest());
        cuerpo.put("idCliente", idLaura);
        registrar(admin, cuerpo).andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSolicitante").value(idLaura));
        cuerpo.put("idCliente", 99999);
        cuerpo.put("nombre", "por-empleado-dos");
        registrar(admin, cuerpo).andExpect(status().isBadRequest());
    }

    @Test
    void sinSesionOSinPermisoNoSeRegistra() throws Exception {
        String token = laura();
        Map<String, Object> cuerpo = datos(idSitioLaura(token), idRegistroAndino(token), "sin-permiso", ".co");
        registrar(null, cuerpo).andExpect(status().isUnauthorized());
        registrar("token-falso", cuerpo).andExpect(status().isUnauthorized());
        registrar(entrar("camila.torres@andinaweb.co", "Chibcha2026*"), cuerpo).andExpect(status().isForbidden());
    }

    @Test
    void rechazaNombreDeContactoDeOchentayUnCaracteres() throws Exception {
        String token = laura();
        Map<String, Object> cuerpo = datos(idSitioLaura(token), idRegistroAndino(token), "nombre-largo", ".co");
        cuerpo.put("titular", contacto("a".repeat(81)));
        registrar(token, cuerpo).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("80")));
        cuerpo.put("titular", contacto("a".repeat(80)));
        registrar(token, cuerpo).andExpect(status().isCreated());
    }

    @Test
    void exigeTitularYUnContactoPorTipo() throws Exception {
        String token = laura();
        Map<String, Object> cuerpo = datos(idSitioLaura(token), idRegistroAndino(token), "sin-titular", ".co");
        cuerpo.remove("titular");
        registrar(token, cuerpo).andExpect(status().isBadRequest());
        cuerpo.put("titular", contacto("Laura Gomez"));
        cuerpo.put("contactos", List.of(
                Map.of("tipo", "TECNICO", "nombre", "Ana", "correo", "ana@correo.co", "telefono", "+573009998877"),
                Map.of("tipo", "TECNICO", "nombre", "Beto", "correo", "beto@correo.co", "telefono", "+573009998878")));
        registrar(token, cuerpo).andExpect(status().isBadRequest());
        cuerpo.put("contactos", List.of(
                Map.of("tipo", "TITULAR", "nombre", "Otro", "correo", "o@correo.co", "telefono", "+573009998877")));
        registrar(token, cuerpo).andExpect(status().isBadRequest());
    }

    @Test
    void laTransferenciaExigeElCodigoDeAutorizacion() throws Exception {
        String token = laura();
        Map<String, Object> cuerpo = datos(idSitioLaura(token), idRegistroAndino(token), "transferida", ".co");
        cuerpo.put("tipo", "TRANSFERENCIA");
        registrar(token, cuerpo).andExpect(status().isBadRequest());
        cuerpo.put("codigoAutorizacion", "   ");
        registrar(token, cuerpo).andExpect(status().isBadRequest());
        cuerpo.put("codigoAutorizacion", "Tr4nsf-8KQ2-ZP61");
        String respuesta = registrar(token, cuerpo).andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("TRANSFERENCIA"))
                .andExpect(jsonPath("$.tieneCodigoAutorizacion").value(true))
                .andReturn().getResponse().getContentAsString();
        assertTrue(!respuesta.contains("Tr4nsf-8KQ2-ZP61"));
    }

    @Test
    void rechazaDominioConSolicitudEnCursoOYaRegistrado() throws Exception {
        String token = laura();
        Map<String, Object> cuerpo = datos(idSitioLaura(token), idRegistroAndino(token), "duplicada", ".co");
        registrar(token, cuerpo).andExpect(status().isCreated());
        registrar(token, cuerpo).andExpect(status().isConflict());
        cuerpo.put("nombre", "lauragomez");
        cuerpo.put("extension", ".com");
        cuerpo.put("idRegistrador", idRegistrador(token, "DomiNet Global"));
        registrar(token, cuerpo).andExpect(status().isConflict());
    }

    @Test
    void rechazaDatosInvalidosDeLaSolicitud() throws Exception {
        String token = laura();
        int sitio = idSitioLaura(token);
        int andino = idRegistroAndino(token);
        registrar(token, datos(sitio, idRegistrador(token, "DomiNet Global"), "extension-ajena", ".co"))
                .andExpect(status().isBadRequest());
        registrar(token, datos(99999, andino, "sitio-ajeno", ".co")).andExpect(status().isBadRequest());
        registrar(token, datos(sitio, 99999, "registrador-fantasma", ".co")).andExpect(status().isBadRequest());
        Map<String, Object> periodo = datos(sitio, andino, "periodo-largo", ".co");
        periodo.put("periodoAnios", 11);
        registrar(token, periodo).andExpect(status().isBadRequest());
        registrar(token, datos(sitio, andino, "con espacio", ".co")).andExpect(status().isBadRequest());
        Map<String, Object> correo = datos(sitio, andino, "correo-malo", ".co");
        correo.put("titular", Map.of("nombre", "Laura", "correo", "no-es-correo", "telefono", "+573001234567"));
        registrar(token, correo).andExpect(status().isBadRequest());
        Map<String, Object> telefono = datos(sitio, andino, "telefono-malo", ".co");
        telefono.put("titular", Map.of("nombre", "Laura", "correo", "l@correo.co", "telefono", "3001234567"));
        registrar(token, telefono).andExpect(status().isBadRequest());
        Map<String, Object> tipo = datos(sitio, andino, "tipo-malo", ".co");
        tipo.put("tipo", "ELIMINACION");
        registrar(token, tipo).andExpect(status().isBadRequest());
        registrar(token, datos(sitio, andino, "extension-larga", "." + "a".repeat(63))).andExpect(status().isBadRequest());
        registrar(token, datos(sitio, andino, "extension-rara", ".co/../x")).andExpect(status().isBadRequest());
        registrar(token, datos(sitio, andino, "extension-con espacio", ". co")).andExpect(status().isBadRequest());
    }
}
