package co.edu.udistrital.chibchaweb.mod08.persistencia;

import co.edu.udistrital.chibchaweb.mod01.persistencia.ConvertidorNumeroTarjeta;
import co.edu.udistrital.chibchaweb.mod01.persistencia.ExcepcionConfiguracionCifrado;
import co.edu.udistrital.chibchaweb.mod08.dominio.RegistroLegado;
import jakarta.persistence.AttributeConverter;
import org.springframework.stereotype.Component;

@Component
public class ConvertidorContenidoLegado implements AttributeConverter<String, String> {

    private static final String PREFIJO_CIFRADO = "AES-256-GCM:";
    private static final String MARCA_ILEGIBLE = "ILEGIBLE:";

    private final ConvertidorNumeroTarjeta cifrado;

    public ConvertidorContenidoLegado(ConvertidorNumeroTarjeta cifrado) {
        this.cifrado = cifrado;
    }

    @Override
    public String convertToDatabaseColumn(String contenido) {
        if (contenido == null) {
            return null;
        }
        String[] pares = contenido.split(";", -1);
        for (int i = 0; i < pares.length; i++) {
            int igual = indiceNumero(pares[i]);
            if (igual > 0 && igual + 1 < pares[i].length()) {
                pares[i] = pares[i].substring(0, igual + 1) + cifrarOConservar(pares[i].substring(igual + 1));
            }
        }
        return String.join(";", pares);
    }

    @Override
    public String convertToEntityAttribute(String almacenado) {
        if (almacenado == null) {
            return null;
        }
        String[] pares = almacenado.split(";", -1);
        for (int i = 0; i < pares.length; i++) {
            int igual = indiceNumero(pares[i]);
            if (igual > 0 && pares[i].startsWith(PREFIJO_CIFRADO, igual + 1)) {
                pares[i] = pares[i].substring(0, igual + 1) + descifrar(pares[i].substring(igual + 1));
            }
        }
        return String.join(";", pares);
    }

    private String cifrarOConservar(String valor) {
        if (valor.startsWith(MARCA_ILEGIBLE) && valor.startsWith(PREFIJO_CIFRADO, MARCA_ILEGIBLE.length())) {
            return valor.substring(MARCA_ILEGIBLE.length());
        }
        return cifrado.cifrar(valor);
    }

    private String descifrar(String valor) {
        try {
            return cifrado.descifrar(valor);
        } catch (ExcepcionConfiguracionCifrado e) {
            return MARCA_ILEGIBLE + valor;
        }
    }

    private static int indiceNumero(String par) {
        int igual = par.indexOf('=');
        return igual > 0 && par.substring(0, igual).trim().equalsIgnoreCase(RegistroLegado.CAMPO_NUMERO) ? igual : -1;
    }
}
