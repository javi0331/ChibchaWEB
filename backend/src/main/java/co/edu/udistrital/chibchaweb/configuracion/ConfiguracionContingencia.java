package co.edu.udistrital.chibchaweb.configuracion;

import co.edu.udistrital.chibchaweb.mod09.persistencia.AlgoritmoCifrado;
import co.edu.udistrital.chibchaweb.mod09.persistencia.AlmacenClaves;
import co.edu.udistrital.chibchaweb.mod09.persistencia.AlmacenClavesEntorno;
import co.edu.udistrital.chibchaweb.mod09.persistencia.CifradoAes256;
import co.edu.udistrital.chibchaweb.mod09.persistencia.CifradoChaCha20;
import co.edu.udistrital.chibchaweb.mod09.persistencia.CifradoTripleDes;
import co.edu.udistrital.chibchaweb.mod09.persistencia.CifradoTwofish;
import co.edu.udistrital.chibchaweb.mod09.persistencia.GestorArchivoContingencia;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracionContingencia {

    private static final String PREFIJO_CLAVES = "CHIBCHAWEB_CLAVE_";

    @Bean
    public AlmacenClaves almacenClaves() {
        return new AlmacenClavesEntorno(PREFIJO_CLAVES);
    }

    @Bean
    public GestorArchivoContingencia gestorArchivoContingencia(
            AlmacenClaves almacenClaves,
            @Value("${chibchaweb.contingencia.ruta:./contingencia/contingencia.log}") String ruta,
            @Value("${chibchaweb.contingencia.algoritmo:AES-256}") String nombreAlgoritmo,
            @Value("${chibchaweb.contingencia.maximo-pendientes:1000}") int maximoPendientes) {
        List<AlgoritmoCifrado> disponibles = List.of(
                new CifradoAes256(), new CifradoChaCha20(), new CifradoTripleDes(), new CifradoTwofish());
        AlgoritmoCifrado elegido = disponibles.stream()
                .filter(a -> a.obtenerNombre().equalsIgnoreCase(nombreAlgoritmo.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Algoritmo de contingencia no soportado: " + nombreAlgoritmo + "."));
        GestorArchivoContingencia gestor = new GestorArchivoContingencia(ruta, elegido, elegido.obtenerNombre(), almacenClaves,
                maximoPendientes);
        disponibles.forEach(gestor::registrarAlgoritmo);
        return gestor;
    }
}
