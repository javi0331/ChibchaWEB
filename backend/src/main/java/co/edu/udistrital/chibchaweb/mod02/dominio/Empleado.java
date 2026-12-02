package co.edu.udistrital.chibchaweb.mod02.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;

public class Empleado {

    private Integer id;

    private TipoDocumento tipoDocumento;

    private String numeroDocumento;

    private String nombres;

    private String apellidos;

    private String correo;

    private String telefono;

    private String cargo;

    private String area;

    private EstadoEmpleado estado;

    private Fecha fechaIngreso;

    protected Empleado() {
    }

    public Empleado(TipoDocumento tipoDocumento, String numeroDocumento, String nombres, String apellidos,
                    String correo, String telefono, String cargo, String area, Fecha fechaIngreso) {
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.correo = correo.toLowerCase();
        this.telefono = telefono;
        this.cargo = cargo;
        this.area = area;
        this.fechaIngreso = fechaIngreso;
        this.estado = EstadoEmpleado.ACTIVO;
    }

    public void actualizarDatos(String nombres, String apellidos, String correo, String telefono) {
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.correo = correo.toLowerCase();
        this.telefono = telefono;
    }

    public void cambiarCargo(String cargo, String area) {
        this.cargo = cargo;
        this.area = area;
    }

    public void inactivar() {
        this.estado = EstadoEmpleado.INACTIVO;
    }

    public void activar() {
        this.estado = EstadoEmpleado.ACTIVO;
    }

    public Boolean estaActivo() {
        return estado == EstadoEmpleado.ACTIVO;
    }

    public String obtenerNombreCompleto() {
        return nombres + " " + apellidos;
    }

    public Integer getId() {
        return id;
    }

    public TipoDocumento getTipoDocumento() {
        return tipoDocumento;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getCorreo() {
        return correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getCargo() {
        return cargo;
    }

    public String getArea() {
        return area;
    }

    public EstadoEmpleado getEstado() {
        return estado;
    }

    public Fecha getFechaIngreso() {
        return fechaIngreso;
    }
}
