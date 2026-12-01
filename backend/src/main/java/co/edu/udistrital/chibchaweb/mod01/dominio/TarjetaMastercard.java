package co.edu.udistrital.chibchaweb.mod01.dominio;

public class TarjetaMastercard extends TarjetaCredito {

    protected TarjetaMastercard() {
    }

    public TarjetaMastercard(String numero, String nombreTitular, Integer mesVencimiento, Integer anioVencimiento) {
        super(numero, nombreTitular, mesVencimiento, anioVencimiento);
    }

    @Override
    protected Boolean esPrefijoValido() {
        int dos = prefijoComoEntero(2);
        int cuatro = prefijoComoEntero(4);
        return (dos >= 51 && dos <= 55) || (cuatro >= 2221 && cuatro <= 2720);
    }

    @Override
    protected Boolean esLongitudValida() {
        return longitudNumero() == 16;
    }
}
