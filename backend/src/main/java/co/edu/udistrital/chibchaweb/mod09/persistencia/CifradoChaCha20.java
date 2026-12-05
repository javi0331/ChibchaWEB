package co.edu.udistrital.chibchaweb.mod09.persistencia;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class CifradoChaCha20 implements AlgoritmoCifrado {

    public static final String NOMBRE = "ChaCha20";
    private static final int BYTES_ETIQUETA = 16;

    private final Integer longitudClaveBits = 256;
    private final Integer longitudNonceBytes = 12;
    private final SecureRandom azar = new SecureRandom();

    public CifradoChaCha20() {
    }

    @Override
    public String obtenerNombre() {
        return NOMBRE;
    }

    @Override
    public String cifrar(String textoPlano, String clave) {
        if (textoPlano == null) {
            throw new IllegalArgumentException("El texto a cifrar es obligatorio.");
        }
        byte[] bytesClave = decodificarClave(clave);
        try {
            byte[] nonce = new byte[longitudNonceBytes];
            azar.nextBytes(nonce);
            Cipher cifrador = Cipher.getInstance("ChaCha20-Poly1305");
            cifrador.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(bytesClave, "ChaCha20"), new IvParameterSpec(nonce));
            byte[] cifrado = cifrador.doFinal(textoPlano.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(nonce.length + cifrado.length).put(nonce).put(cifrado).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo cifrar con " + NOMBRE + ".");
        } finally {
            Arrays.fill(bytesClave, (byte) 0);
        }
    }

    @Override
    public String descifrar(String textoCifrado, String clave) {
        if (textoCifrado == null) {
            throw new IllegalArgumentException("El texto a descifrar es obligatorio.");
        }
        byte[] bytesClave = decodificarClave(clave);
        try {
            byte[] cuerpo = Base64.getDecoder().decode(textoCifrado);
            if (cuerpo.length < longitudNonceBytes + BYTES_ETIQUETA) {
                throw new IllegalArgumentException("Texto cifrado invalido.");
            }
            Cipher cifrador = Cipher.getInstance("ChaCha20-Poly1305");
            cifrador.init(Cipher.DECRYPT_MODE, new SecretKeySpec(bytesClave, "ChaCha20"),
                    new IvParameterSpec(cuerpo, 0, longitudNonceBytes));
            return new String(cifrador.doFinal(cuerpo, longitudNonceBytes, cuerpo.length - longitudNonceBytes), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Texto cifrado invalido o clave incorrecta.");
        } finally {
            Arrays.fill(bytesClave, (byte) 0);
        }
    }

    private byte[] decodificarClave(String clave) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(clave);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("La clave no es Base64 valido.");
        }
        if (bytes.length * 8 != longitudClaveBits) {
            throw new IllegalArgumentException("La clave de " + NOMBRE + " debe tener " + longitudClaveBits + " bits.");
        }
        return bytes;
    }
}
