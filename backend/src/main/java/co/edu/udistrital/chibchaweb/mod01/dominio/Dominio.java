package co.edu.udistrital.chibchaweb.mod01.dominio;

public class Dominio {

    private Integer id;

    private String nombre;

    private EstadoDominio estado;

    private Fecha fechaRegistro;

    private Fecha fechaVencimiento;

    protected Dominio() {
    }

    public Dominio(String nombre, Fecha fechaRegistro, Fecha fechaVencimiento) {
        if (nombre == null || nombre.trim().length() < 4 || nombre.trim().length() > 253) {
            throw new IllegalArgumentException("El nombre del dominio debe tener entre 4 y 253 caracteres.");
        }
        if (fechaRegistro == null || fechaVencimiento == null || !fechaRegistro.esAnterior(fechaVencimiento)) {
            throw new IllegalArgumentException("El vencimiento del dominio debe ser posterior a su registro.");
        }
        this.nombre = nombre.trim().toLowerCase();
        this.fechaRegistro = fechaRegistro;
        this.fechaVencimiento = fechaVencimiento;
        this.estado = EstadoDominio.ACTIVO;
    }

    public String obtenerExtension() {
        int punto = nombre.indexOf('.');
        return punto < 0 ? "" : nombre.substring(punto);
    }

    public void cambiarEstado(EstadoDominio estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado del dominio es obligatorio.");
        }
        this.estado = estado;
    }

    public Boolean estaActivo() {
        return estado == EstadoDominio.ACTIVO;
    }

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public EstadoDominio getEstado() {
        return estado;
    }

    public Fecha getFechaRegistro() {
        return fechaRegistro;
    }

    public Fecha getFechaVencimiento() {
        return fechaVencimiento;
    }
}
