package co.edu.udistrital.chibchaweb.mod05.externo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod05.integracion.ExcepcionPasarelaRegistrador;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServicioWebRegistradorTest {

    @TempDir
    Path raiz;

    private Path salida;
    private ServicioWebRegistrador servicio;

    @BeforeEach
    void preparar() {
        salida = raiz.resolve("salida");
        servicio = new ServicioWebRegistrador(salida.toString());
    }

    private static String xml(String numero) {
        return "<solicitud xmlns=\"urn:x\"><numero>" + numero + "</numero></solicitud>";
    }

    private long archivosBajo(Path carpeta) throws IOException {
        try (Stream<Path> recorrido = Files.walk(carpeta)) {
            return recorrido.filter(Files::isRegularFile).count();
        }
    }

    @Test
    void escribeElArchivoConElNumeroYDevuelveElAcuse() throws IOException {
        assertEquals("SIM-SD-2026-000001", servicio.recibirSolicitud(xml("SD-2026-000001"), "credencial"));
        assertTrue(Files.exists(salida.resolve("SD-2026-000001.xml")));
        servicio.recibirSolicitud(xml("SD-2026-000001"), "credencial");
        assertEquals(1, archivosBajo(salida));
    }

    @Test
    void unNumeroConRutaNoSaleDeLaCarpeta() throws IOException {
        for (String malicioso : new String[] {"../../fuera", "..\\..\\fuera", "SD-2026-000001/../../x",
                "/etc/passwd", "C:\\Windows\\x", "SD-2026-0000011", "SD-2026-00001", "sd-2026-000001", ""}) {
            assertThrows(ExcepcionPasarelaRegistrador.class, () -> servicio.recibirSolicitud(xml(malicioso), "c"));
        }
        assertEquals(0, archivosBajo(raiz));
    }

    @Test
    void rechazaDocumentosSinNumeroOVacios() {
        assertThrows(ExcepcionPasarelaRegistrador.class, () -> servicio.recibirSolicitud("<solicitud/>", "c"));
        assertThrows(ExcepcionPasarelaRegistrador.class, () -> servicio.recibirSolicitud(null, "c"));
    }

    @Test
    void laCarpetaDeSalidaConSegmentosRelativosSeNormaliza() throws IOException {
        ServicioWebRegistrador conRodeos = new ServicioWebRegistrador(raiz.resolve("a/../b").toString());
        conRodeos.recibirSolicitud(xml("SD-2026-000002"), "c");
        assertTrue(Files.exists(raiz.resolve("b").resolve("SD-2026-000002.xml")));
    }
}
