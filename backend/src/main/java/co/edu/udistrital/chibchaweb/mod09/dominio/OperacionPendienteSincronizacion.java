package co.edu.udistrital.chibchaweb.mod09.dominio;

public class OperacionPendienteSincronizacion extends RuntimeException {

    private final String idOperacion;

    public OperacionPendienteSincronizacion(String idOperacion) {
        super("La operacion fue aceptada y queda pendiente de sincronizar.");
        this.idOperacion = idOperacion;
    }

    public String getIdOperacion() {
        return idOperacion;
    }
}
