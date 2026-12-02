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

    private static final Pattern NUMERO = Pattern.compile(
            "<(?:[A-Za-z][A-Za-z0-9]*:)?numero>\\s*(SD-\\d{4}-\\d{6})\\s*</(?:[A-Za-z][A-Za-z0-9]*:)?numero>");

    private final Path carpetaSalida;

    public ServicioWebRegistrador(@Value("${chibchaweb.registrador.carpeta-salida:./salida-xml}") String carpetaSalida) {
        this.carpetaSalida = Path.of(carpetaSalida).toAbsolutePath().normalize();
    }

    public String recibirSolicitud(String xml, String credencial) {
        Matcher coincidencia = xml == null ? null : NUMERO.matcher(xml);
        if (coincidencia == null || !coincidencia.find()) {
            throw new ExcepcionPasarelaRegistrador("El documento no trae un número de solicitud válido.");
        }
        String numero = coincidencia.group(1);
        try {
            Files.createDirectories(carpetaSalida);
            Path destino = carpetaSalida.resolve(numero + ".xml").normalize();
            if (!destino.startsWith(carpetaSalida) || !carpetaSalida.equals(destino.getParent())
                    || Files.isSymbolicLink(destino)) {
                throw new ExcepcionPasarelaRegistrador("La ruta de salida del XML no es segura.");
            }
            Files.writeString(destino, xml, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ExcepcionPasarelaRegistrador("No se pudo escribir el XML de la solicitud.", e);
        }
        return "SIM-" + numero;
    }

    public String consultarEstado(String numeroSolicitud, String credencial) {
        throw new UnsupportedOperationException("La consulta de estado se implementa con CU-31.");
    }
}
