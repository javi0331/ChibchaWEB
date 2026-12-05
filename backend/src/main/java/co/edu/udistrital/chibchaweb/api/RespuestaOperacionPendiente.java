package co.edu.udistrital.chibchaweb.api;

public record RespuestaOperacionPendiente(String estado, String idOperacion) {

    public static final String PENDIENTE_SINCRONIZACION = "PENDIENTE_SINCRONIZACION";

    public static RespuestaOperacionPendiente de(String idOperacion) {
        return new RespuestaOperacionPendiente(PENDIENTE_SINCRONIZACION, idOperacion);
    }
}
