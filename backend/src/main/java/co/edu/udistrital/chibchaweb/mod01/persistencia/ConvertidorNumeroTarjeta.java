package co.edu.udistrital.chibchaweb.mod01.persistencia;

import jakarta.persistence.AttributeConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class ConvertidorNumeroTarjeta implements AttributeConverter<String, String> {

    private static final String ALGORITMO = "AES-256-GCM";
    private static final int BYTES_IV = 12;
    private static final int BITS_ETIQUETA = 128;
    private static final int BYTES_CLAVE = 32;

    private final SecretKeySpec clave;
    private final String idClave;
    private final SecureRandom aleatorio = new SecureRandom();

    public ConvertidorNumeroTarjeta(@Value("${chibchaweb.cifrado.clave:}") String claveBase64,
                                    @Value("${chibchaweb.cifrado.id-clave:clave-2026-01}") String idClave) {
        this.clave = validarClave(claveBase64);
        this.idClave = idClave;
    }

    public String cifrar(String numero) {
        try {
            byte[] iv = new byte[BYTES_IV];
            aleatorio.nextBytes(iv);
            Cipher cifrador = Cipher.getInstance("AES/GCM/NoPadding");
            cifrador.init(Cipher.ENCRYPT_MODE, obtenerClave(), new GCMParameterSpec(BITS_ETIQUETA, iv));
            byte[] cifrado = cifrador.doFinal(numero.getBytes(StandardCharsets.UTF_8));
            byte[] cuerpo = ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array();
            return ALGORITMO + ":" + idClave + ":" + Base64.getEncoder().encodeToString(cuerpo);
        } catch (GeneralSecurityException e) {
            throw new ExcepcionConfiguracionCifrado("No se pudo cifrar el numero de la tarjeta.");
        }
    }

    public String descifrar(String almacenado) {
        String[] partes = almacenado.split(":", 3);
        if (partes.length != 3 || !ALGORITMO.equals(partes[0])) {
            throw new ExcepcionConfiguracionCifrado("Formato de numero cifrado desconocido.");
        }
        try {
            byte[] cuerpo = Base64.getDecoder().decode(partes[2]);
            Cipher cifrador = Cipher.getInstance("AES/GCM/NoPadding");
            cifrador.init(Cipher.DECRYPT_MODE, obtenerClave(), new GCMParameterSpec(BITS_ETIQUETA, cuerpo, 0, BYTES_IV));
            return new String(cifrador.doFinal(cuerpo, BYTES_IV, cuerpo.length - BYTES_IV), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new ExcepcionConfiguracionCifrado("No se pudo descifrar el numero de la tarjeta.");
        }
    }

    private static SecretKeySpec validarClave(String claveBase64) {
        if (claveBase64 == null || claveBase64.isBlank()) {
            throw new ExcepcionConfiguracionCifrado("Falta configurar la clave de cifrado (CHIBCHAWEB_CLAVE_CIFRADO).");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(claveBase64.trim());
        } catch (IllegalArgumentException e) {
            throw new ExcepcionConfiguracionCifrado("La clave de cifrado (CHIBCHAWEB_CLAVE_CIFRADO) no es Base64 valido.");
        }
        if (bytes.length != BYTES_CLAVE) {
            throw new ExcepcionConfiguracionCifrado(
                    "La clave de cifrado (CHIBCHAWEB_CLAVE_CIFRADO) debe tener exactamente 32 bytes en Base64.");
        }
        return new SecretKeySpec(bytes, "AES");
    }

    private SecretKeySpec obtenerClave() {
        return clave;
    }

    @Override
    public String convertToDatabaseColumn(String numero) {
        return numero == null ? null : cifrar(numero);
    }

    @Override
    public String convertToEntityAttribute(String almacenado) {
        return almacenado == null ? null : descifrar(almacenado);
    }
}
