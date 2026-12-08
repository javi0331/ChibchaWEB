package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod08.externo.CarpetaEntradaLegado;
import co.edu.udistrital.chibchaweb.mod08.externo.CarpetaEntradaLegado.ArchivoDisponible;
import co.edu.udistrital.chibchaweb.mod08.externo.ExportacionSistemaLegado.ArchivoLegadoInvalido;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/migracion/archivos")
public class ControladorArchivosMigracion {

    public record RespuestaArchivosMigracion(String carpeta, long tamanoMaximoBytes, List<ArchivoDisponible> archivos) {
    }

    private final CarpetaEntradaLegado carpeta;

    public ControladorArchivosMigracion(CarpetaEntradaLegado carpeta) {
        this.carpeta = carpeta;
    }

    @RequierePermiso(CodigosPermiso.CARGAR_MIGRACION)
    @GetMapping
    public RespuestaArchivosMigracion listar() {
        return new RespuestaArchivosMigracion(carpeta.directorio().getFileName().toString(),
                carpeta.tamanoMaximoBytes(), carpeta.listar());
    }

    @RequierePermiso(CodigosPermiso.CARGAR_MIGRACION)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ArchivoDisponible subir(@RequestParam("archivo") MultipartFile archivo) {
        if (archivo.isEmpty()) {
            throw new ArchivoLegadoInvalido("El archivo está vacío.");
        }
        try (InputStream contenido = archivo.getInputStream()) {
            return carpeta.guardar(archivo.getOriginalFilename(), contenido);
        } catch (IOException e) {
            throw new ArchivoLegadoInvalido("No se pudo leer el archivo enviado.");
        }
    }
}
