package co.edu.udistrital.chibchaweb.mod05.repositorio;

import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class AdaptadorRegistradorXml implements PasarelaRegistrador {

    private final Integer tiempoEsperaSegundos;
    private final TraductorXmlSolicitud traductor;
    private final Path carpetaSalida;

    public AdaptadorRegistradorXml(TraductorXmlSolicitud traductor,
                                   @Value("${chibchaweb.registrador.tiempo-espera-segundos:30}") Integer tiempoEsperaSegundos,
                                   @Value("${chibchaweb.registrador.carpeta-salida:./salida-xml}") String carpetaSalida) {
        if (tiempoEsperaSegundos < 5 || tiempoEsperaSegundos > 120) {
            throw new IllegalArgumentException("El tiempo de espera debe estar entre 5 y 120 segundos.");
        }
        this.traductor = traductor;
        this.tiempoEsperaSegundos = tiempoEsperaSegundos;
        this.carpetaSalida = Path.of(carpetaSalida).toAbsolutePath().normalize();
    }

    @Override
    public String enviar(SolicitudDominio solicitud) {
        String xml = traductor.generar(solicitud);
        String nombreSeguro = solicitud.getNumero().replaceAll("[^A-Za-z0-9_-]", "_");
        try {
            Files.createDirectories(carpetaSalida);
            Files.writeString(carpetaSalida.resolve(nombreSeguro + ".xml"), xml, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ExcepcionPasarelaRegistrador("No se pudo escribir el XML de la solicitud.", e);
        }
        return "SIM-" + nombreSeguro;
    }
}
