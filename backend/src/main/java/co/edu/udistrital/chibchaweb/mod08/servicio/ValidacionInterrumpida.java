package co.edu.udistrital.chibchaweb.mod08.servicio;

public class ValidacionInterrumpida extends IllegalStateException {

    private final Integer numeroLinea;

    public ValidacionInterrumpida(Integer numeroLinea, Throwable causa) {
        super("La validación se interrumpió en la línea " + numeroLinea
                + "; el avance quedó guardado y se continuará desde ahí al reintentar.", causa);
        this.numeroLinea = numeroLinea;
    }

    public Integer getNumeroLinea() {
        return numeroLinea;
    }
}
