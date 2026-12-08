package co.edu.udistrital.chibchaweb.mod08.externo;

import co.edu.udistrital.chibchaweb.mod08.externo.ExportacionSistemaLegado.ArchivoLegadoInvalido;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class CarpetaEntradaLegado {

    public static final Pattern NOMBRE_VALIDO = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._-]{0,99}$");
    private static final Pattern EXTENSION = Pattern.compile("(?i)^.*[.](csv|txt)$");
    private static final int MAXIMO_ARCHIVOS = 200;

    private final Path directorio;
    private final long tamanoMaximoBytes;

    public CarpetaEntradaLegado(
            @Value("${chibchaweb.migracion.carpeta-entrada:./migracion-entrada}") String carpetaEntrada,
            @Value("${chibchaweb.migracion.tamano-maximo-bytes:5242880}") Long tamanoMaximoBytes) {
        this.directorio = Path.of(carpetaEntrada).toAbsolutePath().normalize();
        this.tamanoMaximoBytes = tamanoMaximoBytes;
    }

    public record ArchivoDisponible(String nombre, long tamanoBytes) {
    }

    public Path directorio() {
        return directorio;
    }

    public long tamanoMaximoBytes() {
        return tamanoMaximoBytes;
    }

    public static boolean nombreAceptable(String nombre) {
        return nombre != null && NOMBRE_VALIDO.matcher(nombre).matches() && EXTENSION.matcher(nombre).matches();
    }

    public List<ArchivoDisponible> listar() {
        if (!Files.isDirectory(directorio)) {
            return List.of();
        }
        try (Stream<Path> entradas = Files.list(directorio)) {
            return entradas
                    .filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                    .filter(p -> nombreAceptable(p.getFileName().toString()))
                    .map(p -> new ArchivoDisponible(p.getFileName().toString(), tamano(p)))
                    .sorted(Comparator.comparing(ArchivoDisponible::nombre, String.CASE_INSENSITIVE_ORDER))
                    .limit(MAXIMO_ARCHIVOS)
                    .toList();
        } catch (IOException e) {
            throw new ArchivoLegadoInvalido("No se pudo leer la carpeta de migración.");
        }
    }

    public ArchivoDisponible guardar(String nombre, InputStream contenido) {
        if (!nombreAceptable(nombre)) {
            throw new ArchivoLegadoInvalido("El nombre del archivo solo admite letras, números, punto, guion y guion bajo, y debe terminar en .csv o .txt.");
        }
        Path destino = directorio.resolve(nombre).normalize();
        if (!destino.getParent().equals(directorio)) {
            throw new ArchivoLegadoInvalido("El nombre del archivo no es válido.");
        }
        try {
            Files.createDirectories(directorio);
            try (OutputStream salida = Files.newOutputStream(destino, StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE)) {
                long total = 0;
                byte[] buffer = new byte[8192];
                int leidos;
                while ((leidos = contenido.read(buffer)) != -1) {
                    total += leidos;
                    if (total > tamanoMaximoBytes) {
                        salida.close();
                        Files.deleteIfExists(destino);
                        throw new ArchivoLegadoInvalido("El archivo supera el tamaño máximo permitido de "
                                + tamanoMaximoBytes + " bytes.");
                    }
                    salida.write(buffer, 0, leidos);
                }
                if (total == 0) {
                    salida.close();
                    Files.deleteIfExists(destino);
                    throw new ArchivoLegadoInvalido("El archivo está vacío.");
                }
            }
            return new ArchivoDisponible(nombre, tamano(destino));
        } catch (FileAlreadyExistsException e) {
            throw new IllegalStateException("Ya existe un archivo con ese nombre en la carpeta de migración.");
        } catch (IOException e) {
            throw new ArchivoLegadoInvalido("No se pudo guardar el archivo.");
        }
    }

    private long tamano(Path p) {
        try {
            return Files.size(p);
        } catch (IOException e) {
            return 0;
        }
    }
}
