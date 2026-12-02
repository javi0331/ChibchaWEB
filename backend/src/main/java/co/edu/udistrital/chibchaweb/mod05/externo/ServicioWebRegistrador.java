package co.edu.udistrital.chibchaweb.mod05.externo;

import co.edu.udistrital.chibchaweb.mod05.integracion.ExcepcionPasarelaRegistrador;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ServicioWebRegistrador {

    private static final Pattern NUMERO = Pattern.compile("<(?:[A-Za-z0-9]+:)?numero>([^<]+)</(?:[A-Za-z0-9]+:)?numero>");

    private final Path carpetaSalida;

    public ServicioWebRegistrador(@Value("${chibchaweb.registrador.carpeta-salida:./salida-xml}") String carpetaSalida) {
        this.carpetaSalida = Path.of(carpetaSalida).toAbsolutePath().normalize();
    }

    public String recibirSolicitud(String xml, String credencial) {
        Matcher coincidencia = NUMERO.matcher(xml);
        if (!coincidencia.find()) {
            throw new ExcepcionPasarelaRegistrador("El documento no trae el número de la solicitud.");
        }
        String nombreSeguro = coincidencia.group(1).trim().replaceAll("[^A-Za-z0-9_-]", "_");
        try {
            Files.createDirectories(carpetaSalida);
            Files.writeString(carpetaSalida.resolve(nombreSeguro + ".xml"), xml, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ExcepcionPasarelaRegistrador("No se pudo escribir el XML de la solicitud.", e);
        }
        return "SIM-" + nombreSeguro;
    }

    public String consultarEstado(String numeroSolicitud, String credencial) {
        throw new UnsupportedOperationException("La consulta de estado se implementa con CU-31.");
    }
}
