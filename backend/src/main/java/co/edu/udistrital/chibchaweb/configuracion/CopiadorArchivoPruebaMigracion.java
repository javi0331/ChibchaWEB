package co.edu.udistrital.chibchaweb.configuracion;

import co.edu.udistrital.chibchaweb.mod08.externo.CarpetaEntradaLegado;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "chibchaweb.migracion.copiar-ejemplo", havingValue = "true")
public class CopiadorArchivoPruebaMigracion implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(CopiadorArchivoPruebaMigracion.class);

    private final CarpetaEntradaLegado carpeta;
    private final Path origen;

    public CopiadorArchivoPruebaMigracion(CarpetaEntradaLegado carpeta,
            @Value("${chibchaweb.migracion.archivo-ejemplo:../docs/datos-prueba/exportacion_legado_prueba.csv}") String origen) {
        this.carpeta = carpeta;
        this.origen = Path.of(origen).toAbsolutePath().normalize();
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!Files.isRegularFile(origen)) {
            LOG.info("No se encontro el archivo de ejemplo de migracion: {}", origen);
            return;
        }
        Path destino = carpeta.directorio().resolve(origen.getFileName().toString());
        if (Files.exists(destino)) {
            return;
        }
        try {
            Files.createDirectories(carpeta.directorio());
            Files.copy(origen, destino, StandardCopyOption.COPY_ATTRIBUTES);
            LOG.info("Archivo de ejemplo de migracion copiado a {}", destino);
        } catch (IOException e) {
            LOG.warn("No se pudo copiar el archivo de ejemplo de migracion: {}", e.getMessage());
        }
    }
}
