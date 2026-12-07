package co.edu.udistrital.chibchaweb.mod08.dominio;

import java.util.Optional;

public abstract class ReglaValidacion {

    private Integer id;

    private String codigo;

    private String descripcion;

    private Clasificacion clasificacionSiFalla;

    protected ReglaValidacion() {
    }

    protected ReglaValidacion(String codigo, String descripcion, Clasificacion clasificacionSiFalla) {
        if (codigo == null || codigo.isBlank() || descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La regla requiere su código y su descripción.");
        }
        if (clasificacionSiFalla != Clasificacion.DUDOSO && clasificacionSiFalla != Clasificacion.NO_CONFIABLE) {
            throw new IllegalArgumentException("Una regla solo puede clasificar como DUDOSO o NO_CONFIABLE.");
        }
        this.codigo = codigo;
        this.descripcion = descripcion;
        this.clasificacionSiFalla = clasificacionSiFalla;
    }

    public abstract Optional<String> evaluar(RegistroLegado registro, LoteMigracion lote);

    public Integer getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Clasificacion getClasificacionSiFalla() {
        return clasificacionSiFalla;
    }
}
