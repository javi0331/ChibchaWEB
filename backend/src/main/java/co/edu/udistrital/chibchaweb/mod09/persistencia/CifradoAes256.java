package co.edu.udistrital.chibchaweb.mod09.persistencia;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class CifradoAes256 implements AlgoritmoCifrado {

    public static final String NOMBRE = "AES-256";
    private static final int BYTES_IV = 12;
    private static final int BITS_ETIQUETA = 128;

    private final Integer longitudClaveBits = 256;
    private final String modo = "GCM";
    private final SecureRandom azar = new SecureRandom();

    public CifradoAes256() {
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
            byte[] iv = new byte[BYTES_IV];
            azar.nextBytes(iv);
            Cipher cifrador = Cipher.getInstance("AES/" + modo + "/NoPadding");
            cifrador.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(bytesClave, "AES"), new GCMParameterSpec(BITS_ETIQUETA, iv));
            byte[] cifrado = cifrador.doFinal(textoPlano.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array());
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
            if (cuerpo.length < BYTES_IV + BITS_ETIQUETA / 8) {
                throw new IllegalArgumentException("Texto cifrado invalido.");
            }
            Cipher cifrador = Cipher.getInstance("AES/" + modo + "/NoPadding");
            cifrador.init(Cipher.DECRYPT_MODE, new SecretKeySpec(bytesClave, "AES"), new GCMParameterSpec(BITS_ETIQUETA, cuerpo, 0, BYTES_IV));
            return new String(cifrador.doFinal(cuerpo, BYTES_IV, cuerpo.length - BYTES_IV), StandardCharsets.UTF_8);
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
