package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.Locale;
import java.util.Set;

public class Direccion {

    private static final Set<String> PAISES_ISO = Set.of(Locale.getISOCountries());

    private String lineaDireccion;

    private String ciudad;

    private String region;

    private String codigoPostal;

    private String codigoPais;

    protected Direccion() {
    }

    public Direccion(String lineaDireccion, String ciudad, String region, String codigoPostal, String codigoPais) {
        this.lineaDireccion = lineaDireccion;
        this.ciudad = ciudad;
        this.region = region;
        this.codigoPostal = codigoPostal;
        this.codigoPais = codigoPais == null ? null : codigoPais.toUpperCase();
    }

    public Boolean esValida() {
        return longitudEn(lineaDireccion, 5, 150) && longitudEn(ciudad, 2, 80) && longitudEn(region, 2, 80)
                && codigoPais != null && PAISES_ISO.contains(codigoPais)
                && codigoPostalValido();
    }

    private boolean codigoPostalValido() {
        boolean sinPostal = codigoPostal == null || codigoPostal.isBlank();
        if ("CO".equals(codigoPais)) {
            return !sinPostal && codigoPostal.matches("\\d{6}");
        }
        return sinPostal || codigoPostal.matches("[A-Za-z0-9]{1,10}");
    }

    private static boolean longitudEn(String texto, int minimo, int maximo) {
        if (texto == null) {
            return false;
        }
        int largo = texto.strip().length();
        return largo >= minimo && largo <= maximo;
    }

    public String getLineaDireccion() {
        return lineaDireccion;
    }

    public String getCiudad() {
        return ciudad;
    }

    public String getRegion() {
        return region;
    }

    public String getCodigoPostal() {
        return codigoPostal;
    }

    public String getCodigoPais() {
        return codigoPais;
    }
}
