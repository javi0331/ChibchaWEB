package co.edu.udistrital.chibchaweb.mod01.dominio;

public class TarjetaVisa extends TarjetaCredito {

    protected TarjetaVisa() {
    }

    public TarjetaVisa(String numero, String nombreTitular, Integer mesVencimiento, Integer anioVencimiento) {
        super(numero, nombreTitular, mesVencimiento, anioVencimiento);
    }

    @Override
    protected Boolean esPrefijoValido() {
        return prefijoComoEntero(1) == 4;
    }

    @Override
    protected Boolean esLongitudValida() {
        int longitud = longitudNumero();
        return longitud == 13 || longitud == 16;
    }
}
