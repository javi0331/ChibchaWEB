package co.edu.udistrital.chibchaweb.mod01.dominio;

public class PaqueteHosting {

    private Integer id;

    private String nombre;

    private Boolean activo;

    private String descripcion;

    protected PaqueteHosting() {
    }

    public PaqueteHosting(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.activo = true;
    }

    public void modificar(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public void desactivar() {
        this.activo = false;
    }

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Boolean getActivo() {
        return activo;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
