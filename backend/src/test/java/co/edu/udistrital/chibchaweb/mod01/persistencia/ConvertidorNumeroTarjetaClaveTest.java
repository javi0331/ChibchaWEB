package co.edu.udistrital.chibchaweb.mod01.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class ConvertidorNumeroTarjetaClaveTest {

    private static final String CLAVE_32 = Base64.getEncoder().encodeToString(new byte[32]);

    @Test
    void aceptaUnaClaveDe32Bytes() {
        ConvertidorNumeroTarjeta convertidor = new ConvertidorNumeroTarjeta(CLAVE_32, "clave-2026-01");
        assertEquals("4111111111111111", convertidor.descifrar(convertidor.cifrar("4111111111111111")));
    }

    @Test
    void rechazaAlArrancarUnaClaveVaciaCortaOQueNoEsBase64SinImprimirla() {
        String corta = Base64.getEncoder().encodeToString(new byte[16]);
        for (String clave : new String[] {"", "   ", null, corta, "no-es-base64!!"}) {
            ExcepcionConfiguracionCifrado e = assertThrows(ExcepcionConfiguracionCifrado.class,
                    () -> new ConvertidorNumeroTarjeta(clave, "clave-2026-01"));
            assertFalse(clave != null && !clave.isBlank() && e.getMessage().contains(clave));
        }
    }

    @Test
    void unTextoCifradoCorruptoSeReportaComoFalloDeConfiguracionSinDetalle() {
        ConvertidorNumeroTarjeta convertidor = new ConvertidorNumeroTarjeta(CLAVE_32, "clave-2026-01");
        ExcepcionConfiguracionCifrado e = assertThrows(ExcepcionConfiguracionCifrado.class,
                () -> convertidor.descifrar("AES-256-GCM:clave-2026-01:AAAA"));
        assertEquals("No se pudo descifrar el numero de la tarjeta.", e.getMessage());
    }
}
