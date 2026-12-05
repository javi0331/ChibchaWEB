package co.edu.udistrital.chibchaweb.mod09.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class AlgoritmosCifradoTest {

    private static final String MAESTRA = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private static final String PAN = "4111111111111111";
    private static final AlmacenClavesEntorno ALMACEN = new AlmacenClavesEntorno("P_", nombre -> "P_CIFRADO".equals(nombre) ? MAESTRA : null);

    static Stream<AlgoritmoCifrado> algoritmos() {
        return Stream.of(new CifradoAes256(), new CifradoChaCha20(), new CifradoTripleDes(), new CifradoTwofish());
    }

    @ParameterizedTest
    @MethodSource("algoritmos")
    void idaYVueltaConTextoUnicode(AlgoritmoCifrado algoritmo) {
        String clave = ALMACEN.obtenerClave(algoritmo.obtenerNombre());
        for (String texto : List.of(PAN, "", "titular: Nunez ñ €", "x".repeat(1000))) {
            String cifrado = algoritmo.cifrar(texto, clave);
            assertFalse(cifrado.contains(PAN));
            assertEquals(texto, algoritmo.descifrar(cifrado, clave));
        }
    }

    @ParameterizedTest
    @MethodSource("algoritmos")
    void cadaCifradoUsaUnIvDistinto(AlgoritmoCifrado algoritmo) {
        String clave = ALMACEN.obtenerClave(algoritmo.obtenerNombre());
        assertNotEquals(algoritmo.cifrar(PAN, clave), algoritmo.cifrar(PAN, clave));
    }

    @ParameterizedTest
    @MethodSource("algoritmos")
    void rechazaTextoManipuladoOClaveIncorrecta(AlgoritmoCifrado algoritmo) {
        String clave = ALMACEN.obtenerClave(algoritmo.obtenerNombre());
        byte[] cuerpo = Base64.getDecoder().decode(algoritmo.cifrar(PAN, clave));
        cuerpo[cuerpo.length / 2] ^= 1;
        String manipulado = Base64.getEncoder().encodeToString(cuerpo);
        assertThrows(IllegalArgumentException.class, () -> algoritmo.descifrar(manipulado, clave));
        String otraClave = ALMACEN.obtenerClave(algoritmo.obtenerNombre().equals("AES-256") ? "ChaCha20" : "AES-256");
        String cifrado = algoritmo.cifrar(PAN, clave);
        assertThrows(IllegalArgumentException.class, () -> algoritmo.descifrar(cifrado, otraClave));
        assertThrows(IllegalArgumentException.class, () -> algoritmo.descifrar("AAAA", clave));
    }

    @ParameterizedTest
    @MethodSource("algoritmos")
    void rechazaClavesDeLongitudIncorrecta(AlgoritmoCifrado algoritmo) {
        String corta = Base64.getEncoder().encodeToString(new byte[7]);
        assertThrows(IllegalArgumentException.class, () -> algoritmo.cifrar(PAN, corta));
        assertThrows(IllegalArgumentException.class, () -> algoritmo.cifrar(null, ALMACEN.obtenerClave(algoritmo.obtenerNombre())));
    }

    @org.junit.jupiter.api.Test
    void cadaAlgoritmoRecibeUnaClaveDistinta() {
        List<String> claves = algoritmos().map(a -> ALMACEN.obtenerClave(a.obtenerNombre())).toList();
        assertEquals(4, claves.stream().distinct().count());
    }

    @org.junit.jupiter.api.Test
    void losNombresCoincidenConLosDelAlmacenDeClaves() {
        assertEquals(List.of("AES-256", "ChaCha20", "3DES", "Twofish"),
                algoritmos().map(AlgoritmoCifrado::obtenerNombre).toList());
        Function<AlgoritmoCifrado, String> clave = a -> ALMACEN.obtenerClave(a.obtenerNombre());
        algoritmos().forEach(a -> a.descifrar(a.cifrar("ok", clave.apply(a)), clave.apply(a)));
    }
}
