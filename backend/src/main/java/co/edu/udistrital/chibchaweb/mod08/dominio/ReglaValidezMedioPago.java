package co.edu.udistrital.chibchaweb.mod08.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaDiners;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaMastercard;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import java.util.Locale;
import java.util.Optional;

public class ReglaValidezMedioPago extends ReglaValidacion {

    public static final String CODIGO = "R-MED-01";

    public ReglaValidezMedioPago() {
        super(CODIGO, "La tarjeta del registro supera la validación de su franquicia.", Clasificacion.NO_CONFIABLE);
    }

    @Override
    public Optional<String> evaluar(RegistroLegado registro, LoteMigracion lote) {
        if (registro.getTipo() != TipoRegistroLegado.MEDIO_PAGO) {
            return Optional.empty();
        }
        Optional<String> franquicia = registro.obtenerCampo("franquicia");
        Optional<String> numero = registro.obtenerCampo(RegistroLegado.CAMPO_NUMERO);
        Integer mes = entero(registro.obtenerCampo("mes"));
        Integer anio = entero(registro.obtenerCampo("anio"));
        if (franquicia.isEmpty() || numero.isEmpty() || mes == null || anio == null) {
            return Optional.of("El medio de pago " + registro.getClaveLegada()
                    + " no trae franquicia, número o vencimiento utilizables.");
        }
        String titular = titular(registro, lote);
        TarjetaCredito tarjeta = construir(franquicia.get().trim().toUpperCase(Locale.ROOT), numero.get().trim(),
                titular, mes, anio);
        if (tarjeta == null) {
            return Optional.of("La franquicia del medio de pago " + registro.getClaveLegada() + " no es reconocida.");
        }
        if (!tarjeta.esValido()) {
            return Optional.of("La tarjeta " + tarjeta.obtenerNumeroEnmascarado() + " del medio de pago "
                    + registro.getClaveLegada() + " no supera la validación de su franquicia.");
        }
        return Optional.empty();
    }

    private TarjetaCredito construir(String franquicia, String numero, String titular, Integer mes, Integer anio) {
        return switch (franquicia) {
            case "VISA" -> new TarjetaVisa(numero, titular, mes, anio);
            case "MASTERCARD" -> new TarjetaMastercard(numero, titular, mes, anio);
            case "DINERS" -> new TarjetaDiners(numero, titular, mes, anio);
            default -> null;
        };
    }

    private String titular(RegistroLegado registro, LoteMigracion lote) {
        Optional<String> propio = registro.obtenerCampo("titular");
        if (propio.isPresent()) {
            return propio.get();
        }
        return registro.obtenerCampo("clienteLegado")
                .flatMap(clave -> lote.buscarRegistro(TipoRegistroLegado.CLIENTE, clave))
                .map(cliente -> (cliente.obtenerCampo("nombres").orElse("") + " "
                        + cliente.obtenerCampo("apellidos").orElse("")).trim())
                .orElse("");
    }

    private static Integer entero(Optional<String> texto) {
        if (texto.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(texto.get().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
