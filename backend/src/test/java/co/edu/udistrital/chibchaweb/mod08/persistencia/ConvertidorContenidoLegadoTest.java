package co.edu.udistrital.chibchaweb.mod08.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.persistencia.ConvertidorNumeroTarjeta;
import org.junit.jupiter.api.Test;

class ConvertidorContenidoLegadoTest {

    private static final String CLAVE_A = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final String CLAVE_B = "ZmVkY2JhOTg3NjU0MzIxMGZlZGNiYTk4NzY1NDMyMTA=";
    private static final String PAN = "4111111111111111";

    private ConvertidorContenidoLegado convertidor(String clave) {
        return new ConvertidorContenidoLegado(new ConvertidorNumeroTarjeta(clave, "clave-prueba"));
    }

    @Test
    void siElDescifradoFallaNoSeDestruyeElNumeroCifrado() {
        String original = "clienteLegado=CLI-1;franquicia=VISA;numero=" + PAN + ";mes=8";
        String almacenado = convertidor(CLAVE_A).convertToDatabaseColumn(original);
        assertFalse(almacenado.contains(PAN));

        ConvertidorContenidoLegado conOtraClave = convertidor(CLAVE_B);
        String leido = conOtraClave.convertToEntityAttribute(almacenado);
        assertTrue(leido.contains("numero=ILEGIBLE:AES-256-GCM:"));
        assertFalse(leido.contains(PAN));

        String reescrito = conOtraClave.convertToDatabaseColumn(leido);
        assertEquals(almacenado, reescrito);
        assertEquals(original, convertidor(CLAVE_A).convertToEntityAttribute(reescrito));
    }

    @Test
    void unValorQueImitaLaMarcaPeroNoEstaCifradoSeCifra() {
        String contenido = "numero=ILEGIBLE:" + PAN;
        String almacenado = convertidor(CLAVE_A).convertToDatabaseColumn(contenido);
        assertFalse(almacenado.contains(PAN));
        assertTrue(almacenado.startsWith("numero=AES-256-GCM:"));
        assertEquals(contenido, convertidor(CLAVE_A).convertToEntityAttribute(almacenado));
    }
}
