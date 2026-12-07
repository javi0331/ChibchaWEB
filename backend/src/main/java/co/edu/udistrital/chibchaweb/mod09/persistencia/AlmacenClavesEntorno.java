package co.edu.udistrital.chibchaweb.mod09.persistencia;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.function.Function;

public class AlmacenClavesEntorno implements AlmacenClaves {

    static final String ID_CLAVE_MAESTRA = "CIFRADO";
    private static final int BYTES_CLAVE_MAESTRA = 32;
    private static final String HMAC = "HmacSHA256";
    private static final int BYTES_HASH = 32;
    private static final Map<String, Integer> LONGITUDES = Map.of(
            "AES-256", 32,
            "ChaCha20", 32,
            "3DES", 24,
            "Twofish", 32,
            ID_CLAVE_INTEGRIDAD, 32);

    private final String prefijo;
    private final Function<String, String> lectorEntorno;

    public AlmacenClavesEntorno(String prefijo) {
        this(prefijo, System::getenv);
    }

    AlmacenClavesEntorno(String prefijo, Function<String, String> lectorEntorno) {
        this.prefijo = prefijo;
        this.lectorEntorno = lectorEntorno;
    }

    @Override
    public String obtenerClave(String idClave) {
        Integer longitud = idClave == null ? null : LONGITUDES.get(idClave);
        if (longitud == null) {
            throw new IllegalArgumentException("Algoritmo de cifrado no soportado: " + idClave);
        }
        byte[] maestra = leerClaveMaestra();
        try {
            byte[] derivada = hkdfSha256(maestra, null, idClave.getBytes(java.nio.charset.StandardCharsets.UTF_8), longitud);
            return Base64.getEncoder().encodeToString(derivada);
        } finally {
            Arrays.fill(maestra, (byte) 0);
        }
    }

    private byte[] leerClaveMaestra() {
        String variable = prefijo + ID_CLAVE_MAESTRA;
        String valor = lectorEntorno.apply(variable);
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("Falta configurar la variable de entorno " + variable + ".");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(valor.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("La variable " + variable + " no es Base64 valido.");
        }
        if (bytes.length != BYTES_CLAVE_MAESTRA) {
            throw new IllegalStateException("La variable " + variable + " debe tener exactamente 32 bytes en Base64.");
        }
        return bytes;
    }

    static byte[] hkdfSha256(byte[] material, byte[] sal, byte[] info, int longitud) {
        if (longitud < 1 || longitud > 255 * BYTES_HASH) {
            throw new IllegalArgumentException("Longitud de salida invalida para HKDF.");
        }
        try {
            byte[] salEfectiva = sal == null || sal.length == 0 ? new byte[BYTES_HASH] : sal;
            Mac extraccion = Mac.getInstance(HMAC);
            extraccion.init(new SecretKeySpec(salEfectiva, HMAC));
            byte[] clavePseudoaleatoria = extraccion.doFinal(material);
            Mac expansion = Mac.getInstance(HMAC);
            expansion.init(new SecretKeySpec(clavePseudoaleatoria, HMAC));
            byte[] salida = new byte[longitud];
            byte[] anterior = new byte[0];
            int escritos = 0;
            for (int contador = 1; escritos < longitud; contador++) {
                expansion.update(anterior);
                expansion.update(info);
                expansion.update((byte) contador);
                anterior = expansion.doFinal();
                int copiar = Math.min(anterior.length, longitud - escritos);
                System.arraycopy(anterior, 0, salida, escritos, copiar);
                escritos += copiar;
            }
            Arrays.fill(clavePseudoaleatoria, (byte) 0);
            return salida;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 no esta disponible.", e);
        }
    }
}
