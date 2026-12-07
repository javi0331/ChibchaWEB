package co.edu.udistrital.chibchaweb.mod08.dominio;

public class Inconsistencia {

    public static final int LONGITUD_MAXIMA_DETALLE = 500;

    private Integer id;

    private String detalle;

    private ReglaValidacion regla;

    protected Inconsistencia() {
    }

    public Inconsistencia(ReglaValidacion regla, String detalle) {
        if (regla == null) {
            throw new IllegalArgumentException("La inconsistencia requiere la regla incumplida.");
        }
        if (detalle == null || detalle.isBlank()) {
            throw new IllegalArgumentException("La inconsistencia requiere su detalle.");
        }
        this.regla = regla;
        this.detalle = detalle.length() > LONGITUD_MAXIMA_DETALLE
                ? detalle.substring(0, LONGITUD_MAXIMA_DETALLE) : detalle;
    }

    public Integer getId() {
        return id;
    }

    public String getDetalle() {
        return detalle;
    }

    public ReglaValidacion getRegla() {
        return regla;
    }
}
