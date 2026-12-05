package co.edu.udistrital.chibchaweb.mod09.persistencia;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.Provider;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.bouncycastle.jce.provider.BouncyCastleProvider;

public class CifradoTwofish implements AlgoritmoCifrado {

    public static final String NOMBRE = "Twofish";
    private static final int BYTES_IV = 16;
    private static final int BYTES_ETIQUETA = 32;
    private static final String HMAC = "HmacSHA256";
    private static final Provider PROVEEDOR = new BouncyCastleProvider();

    private final Integer longitudClaveBits = 256;
    private final String modo = "CBC";
    private final SecureRandom azar = new SecureRandom();

    public CifradoTwofish() {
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
        byte[] claveMac = derivarClaveMac(bytesClave);
        try {
            byte[] iv = new byte[BYTES_IV];
            azar.nextBytes(iv);
            Cipher cifrador = crearCifrador();
            cifrador.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(bytesClave, "Twofish"), new IvParameterSpec(iv));
            byte[] cifrado = cifrador.doFinal(textoPlano.getBytes(StandardCharsets.UTF_8));
            byte[] cuerpo = ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array();
            byte[] etiqueta = calcularEtiqueta(claveMac, cuerpo, cuerpo.length);
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(cuerpo.length + etiqueta.length).put(cuerpo).put(etiqueta).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo cifrar con " + NOMBRE + ".");
        } finally {
            Arrays.fill(bytesClave, (byte) 0);
            Arrays.fill(claveMac, (byte) 0);
        }
    }

    @Override
    public String descifrar(String textoCifrado, String clave) {
        if (textoCifrado == null) {
            throw new IllegalArgumentException("El texto a descifrar es obligatorio.");
        }
        byte[] bytesClave = decodificarClave(clave);
        byte[] claveMac = derivarClaveMac(bytesClave);
        try {
            byte[] todo = Base64.getDecoder().decode(textoCifrado);
            int largoCuerpo = todo.length - BYTES_ETIQUETA;
            if (largoCuerpo < BYTES_IV) {
                throw new IllegalArgumentException("Texto cifrado invalido.");
            }
            byte[] esperada = calcularEtiqueta(claveMac, todo, largoCuerpo);
            byte[] recibida = Arrays.copyOfRange(todo, largoCuerpo, todo.length);
            if (!MessageDigest.isEqual(esperada, recibida)) {
                throw new IllegalArgumentException("Autenticacion fallida.");
            }
            Cipher cifrador = crearCifrador();
            cifrador.init(Cipher.DECRYPT_MODE, new SecretKeySpec(bytesClave, "Twofish"), new IvParameterSpec(todo, 0, BYTES_IV));
            return new String(cifrador.doFinal(todo, BYTES_IV, largoCuerpo - BYTES_IV), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Texto cifrado invalido o clave incorrecta.");
        } finally {
            Arrays.fill(bytesClave, (byte) 0);
            Arrays.fill(claveMac, (byte) 0);
        }
    }

    private Cipher crearCifrador() throws GeneralSecurityException {
        return Cipher.getInstance("Twofish/" + modo + "/PKCS5Padding", PROVEEDOR);
    }

    private static byte[] derivarClaveMac(byte[] bytesClave) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(bytesClave, HMAC));
            return mac.doFinal(("mac:" + NOMBRE).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 no esta disponible.", e);
        }
    }

    private static byte[] calcularEtiqueta(byte[] claveMac, byte[] datos, int largo) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(claveMac, HMAC));
            mac.update(datos, 0, largo);
            return mac.doFinal();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 no esta disponible.", e);
        }
    }

    private byte[] decodificarClave(String clave) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(clave);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("La clave no es Base64 valido.");
        }
        if (bytes.length != 32) {
            throw new IllegalArgumentException("La clave de " + NOMBRE + " debe tener 32 bytes.");
        }
        return bytes;
    }
}
