package co.edu.udistrital.chibchaweb.mod01.dominio;

public class PlanPago {

    private Integer id;

    private String nombre;

    private Integer mesesPeriodo;

    private Boolean activo;

    protected PlanPago() {
    }

    public PlanPago(String nombre, Integer mesesPeriodo) {
        this.nombre = nombre;
        this.mesesPeriodo = mesesPeriodo;
        this.activo = true;
    }

    public void modificar(String nombre, Integer mesesPeriodo) {
        this.nombre = nombre;
        this.mesesPeriodo = mesesPeriodo;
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

    public Integer getMesesPeriodo() {
        return mesesPeriodo;
    }

    public Boolean getActivo() {
        return activo;
    }
}
