package co.edu.udistrital.chibchaweb.mod01.dominio;

public class AutorizacionTratamientoDatos {

    private Integer id;

    private String versionPolitica;

    private FechaHora fechaAceptacion;

    protected AutorizacionTratamientoDatos() {
    }

    public AutorizacionTratamientoDatos(String versionPolitica, FechaHora fechaAceptacion) {
        if (versionPolitica == null || versionPolitica.isBlank() || versionPolitica.length() > 20) {
            throw new IllegalArgumentException("La versión de la política es obligatoria y de hasta 20 caracteres.");
        }
        if (fechaAceptacion == null) {
            throw new IllegalArgumentException("La fecha de aceptación es obligatoria.");
        }
        this.versionPolitica = versionPolitica.trim();
        this.fechaAceptacion = fechaAceptacion;
    }

    public Integer getId() {
        return id;
    }

    public String getVersionPolitica() {
        return versionPolitica;
    }

    public FechaHora getFechaAceptacion() {
        return fechaAceptacion;
    }
}
