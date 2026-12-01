package co.edu.udistrital.chibchaweb.mod01.dominio;

public class TarjetaDiners extends TarjetaCredito {

    protected TarjetaDiners() {
    }

    public TarjetaDiners(String numero, String nombreTitular, Integer mesVencimiento, Integer anioVencimiento) {
        super(numero, nombreTitular, mesVencimiento, anioVencimiento);
    }

    @Override
    protected Boolean esPrefijoValido() {
        int dos = prefijoComoEntero(2);
        int tres = prefijoComoEntero(3);
        return dos == 36 || dos == 38 || (tres >= 300 && tres <= 305);
    }

    @Override
    protected Boolean esLongitudValida() {
        return longitudNumero() == 14;
    }
}
