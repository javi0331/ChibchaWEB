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

    private final String claveBase64;
    private final String idClave;
    private final SecureRandom aleatorio = new SecureRandom();

    public ConvertidorNumeroTarjeta(@Value("${chibchaweb.cifrado.clave:}") String claveBase64,
                                    @Value("${chibchaweb.cifrado.id-clave:clave-2026-01}") String idClave) {
        this.claveBase64 = claveBase64;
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
            throw new IllegalStateException("No se pudo cifrar el numero de la tarjeta.", e);
        }
    }

    public String descifrar(String almacenado) {
        String[] partes = almacenado.split(":", 3);
        if (partes.length != 3 || !ALGORITMO.equals(partes[0])) {
            throw new IllegalStateException("Formato de numero cifrado desconocido.");
        }
        try {
            byte[] cuerpo = Base64.getDecoder().decode(partes[2]);
            Cipher cifrador = Cipher.getInstance("AES/GCM/NoPadding");
            cifrador.init(Cipher.DECRYPT_MODE, obtenerClave(), new GCMParameterSpec(BITS_ETIQUETA, cuerpo, 0, BYTES_IV));
            return new String(cifrador.doFinal(cuerpo, BYTES_IV, cuerpo.length - BYTES_IV), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("No se pudo descifrar el numero de la tarjeta.", e);
        }
    }

    private SecretKeySpec obtenerClave() {
        if (claveBase64 == null || claveBase64.isBlank()) {
            throw new ExcepcionConfiguracionCifrado("Falta configurar chibchaweb.cifrado.clave (CHIBCHAWEB_CLAVE_CIFRADO).");
        }
        byte[] clave = Base64.getDecoder().decode(claveBase64);
        if (clave.length != BYTES_CLAVE) {
            throw new ExcepcionConfiguracionCifrado("La clave de cifrado debe tener 32 bytes en Base64.");
        }
        return new SecretKeySpec(clave, "AES");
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
