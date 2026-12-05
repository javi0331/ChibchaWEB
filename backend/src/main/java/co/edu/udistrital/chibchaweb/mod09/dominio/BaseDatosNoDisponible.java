package co.edu.udistrital.chibchaweb.mod09.dominio;

public class BaseDatosNoDisponible extends RuntimeException {

    public BaseDatosNoDisponible(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }

    public BaseDatosNoDisponible(String mensaje) {
        super(mensaje);
    }
}
