package co.edu.udistrital.chibchaweb.mod05.repositorio;

public class ExcepcionPasarelaRegistrador extends RuntimeException {

    public ExcepcionPasarelaRegistrador(String mensaje) {
        super(mensaje);
    }

    public ExcepcionPasarelaRegistrador(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
