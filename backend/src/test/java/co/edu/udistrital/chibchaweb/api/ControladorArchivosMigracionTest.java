package co.edu.udistrital.chibchaweb.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pruebasarchivosmigracion;DB_CLOSE_DELAY=-1",
        "chibchaweb.migracion.tamano-maximo-bytes=100"})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorArchivosMigracionTest extends BaseApiSolicitudes {

    private static final Path CARPETA = crearCarpeta();
    private static final String RUTA = "/api/migracion/archivos";

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("chibchaweb.migracion.carpeta-entrada", CARPETA::toString);
    }

    private static Path crearCarpeta() {
        try {
            return Files.createTempDirectory("migracion-archivos");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private org.springframework.test.web.servlet.ResultActions subir(String token, String nombre, String contenido) throws Exception {
        MockMultipartFile archivo = new MockMultipartFile("archivo", nombre, "text/csv",
                contenido.getBytes(StandardCharsets.UTF_8));
        return mvc.perform(multipart(RUTA).file(archivo).header("Authorization", "Bearer " + token));
    }

    @Test
    void listaVaciaYLuegoConArchivosSoloDeLaCarpeta() throws Exception {
        try (var restos = Files.list(CARPETA)) {
            for (Path p : restos.toList()) {
                Files.deleteIfExists(p);
            }
        }
        String token = administrador();
        mvc.perform(get(RUTA).header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.archivos.length()").value(0));
        Files.writeString(CARPETA.resolve("uno.csv"), "x");
        Files.writeString(CARPETA.resolve("notas.pdf"), "x");
        Files.createDirectory(CARPETA.resolve("carpeta.csv"));
        mvc.perform(get(RUTA).header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.archivos.length()").value(1))
                .andExpect(jsonPath("$.archivos[0].nombre").value("uno.csv"));
    }

    @Test
    void subirGuardaElArchivoYRechazaDuplicadosNombresMalosYExceso() throws Exception {
        String token = administrador();
        subir(token, "subido.csv", "CLIENTE;1").andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("subido.csv"));
        assertTrue(Files.exists(CARPETA.resolve("subido.csv")));
        subir(token, "subido.csv", "CLIENTE;1").andExpect(status().isConflict());
        subir(token, "../escape.csv", "x").andExpect(status().isBadRequest());
        subir(token, "malo.exe", "x").andExpect(status().isBadRequest());
        subir(token, "grande.csv", "x".repeat(200)).andExpect(status().isBadRequest());
        assertFalse(Files.exists(CARPETA.resolve("grande.csv")));
        assertFalse(Files.exists(CARPETA.getParent().resolve("escape.csv")));
    }

    @Test
    void exigeSesionYPermiso() throws Exception {
        mvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
        mvc.perform(get(RUTA).header("Authorization", "Bearer " + laura())).andExpect(status().isForbidden());
        subir(laura(), "otro.csv", "x").andExpect(status().isForbidden());
    }
}
