package co.edu.udistrital.chibchaweb.mod09.persistencia;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class AlmacenClavesEntornoTest {

    private static final String PREFIJO = "CHIBCHAWEB_CLAVE_";
    private static final String MAESTRA = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    private static AlmacenClavesEntorno con(String valor) {
        Function<String, String> lector = nombre -> nombre.equals(PREFIJO + "CIFRADO") ? valor : null;
        return new AlmacenClavesEntorno(PREFIJO, lector);
    }

    @Test
    void coincideConElVectorUnoDelRfc5869() {
        byte[] ikm = new byte[22];
        java.util.Arrays.fill(ikm, (byte) 0x0b);
        byte[] sal = HexFormat.of().parseHex("000102030405060708090a0b0c");
        byte[] info = HexFormat.of().parseHex("f0f1f2f3f4f5f6f7f8f9");
        byte[] esperado = HexFormat.of().parseHex(
                "3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf34007208d5b887185865");
        assertArrayEquals(esperado, AlmacenClavesEntorno.hkdfSha256(ikm, sal, info, 42));
    }

    @Test
    void derivaCuatroClavesDistintasConLaLongitudDeCadaAlgoritmo() {
        AlmacenClavesEntorno almacen = con(MAESTRA);
        Map<String, Integer> longitudes = Map.of("AES-256", 32, "ChaCha20", 32, "3DES", 24, "Twofish", 32);
        longitudes.forEach((algoritmo, bytes) ->
                assertEquals(bytes, Base64.getDecoder().decode(almacen.obtenerClave(algoritmo)).length));
        List<String> claves = longitudes.keySet().stream().map(almacen::obtenerClave).toList();
        assertEquals(4, claves.stream().distinct().count());
        claves.forEach(c -> assertNotEquals(MAESTRA, c));
    }

    @Test
    void esDeterminista() {
        assertEquals(con(MAESTRA).obtenerClave("AES-256"), con(MAESTRA).obtenerClave("AES-256"));
    }

    @Test
    void otraClaveMaestraDaOtrasClaves() {
        String otra = Base64.getEncoder().encodeToString("abcdef0123456789abcdef0123456789".getBytes());
        assertNotEquals(con(MAESTRA).obtenerClave("AES-256"), con(otra).obtenerClave("AES-256"));
    }

    @Test
    void rechazaAlgoritmoDesconocidoYClaveMaestraInvalida() {
        assertThrows(IllegalArgumentException.class, () -> con(MAESTRA).obtenerClave("RC4"));
        assertThrows(IllegalStateException.class, () -> con(null).obtenerClave("AES-256"));
        assertThrows(IllegalStateException.class, () -> con("no es base64!").obtenerClave("AES-256"));
        assertThrows(IllegalStateException.class,
                () -> con(Base64.getEncoder().encodeToString(new byte[16])).obtenerClave("AES-256"));
    }

    @Test
    void derivaUnaClaveDeIntegridadDistintaDeLasDeCifrado() {
        AlmacenClavesEntorno almacen = con(MAESTRA);
        String integridad = almacen.obtenerClave(AlmacenClaves.ID_CLAVE_INTEGRIDAD);
        assertEquals(32, Base64.getDecoder().decode(integridad).length);
        for (String algoritmo : List.of("AES-256", "ChaCha20", "3DES", "Twofish")) {
            assertNotEquals(integridad, almacen.obtenerClave(algoritmo));
        }
    }
}
