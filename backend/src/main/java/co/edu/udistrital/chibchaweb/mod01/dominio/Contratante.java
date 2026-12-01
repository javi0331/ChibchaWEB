package co.edu.udistrital.chibchaweb.mod01.dominio;

public abstract class Contratante {

    private Integer id;

    private TipoDocumento tipoDocumento;

    private String numeroDocumento;

    private String correo;

    private String telefono;

    private EstadoContratante estado;

    private Fecha fechaRegistro;

    private Direccion direccion;

    protected Contratante() {
    }

    protected Contratante(TipoDocumento tipoDocumento, String numeroDocumento, String correo, String telefono,
                          Direccion direccion, Fecha fechaRegistro) {
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.correo = correo.toLowerCase();
        this.telefono = telefono;
        this.direccion = direccion;
        this.fechaRegistro = fechaRegistro;
        this.estado = EstadoContratante.ACTIVO;
    }

    public abstract String obtenerNombreCompleto();

    public void actualizarContacto(String correo, String telefono) {
        this.correo = correo.toLowerCase();
        this.telefono = telefono;
    }

    public void cambiarDireccion(Direccion direccion) {
        if (direccion == null || !direccion.esValida()) {
            throw new IllegalArgumentException("La direccion no es valida.");
        }
        this.direccion = direccion;
    }

    public void darDeBaja() {
        this.estado = EstadoContratante.INACTIVO;
    }

    public Boolean estaActivo() {
        return estado == EstadoContratante.ACTIVO;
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

    public String getCorreo() {
        return correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public EstadoContratante getEstado() {
        return estado;
    }

    public Fecha getFechaRegistro() {
        return fechaRegistro;
    }

    public Direccion getDireccion() {
        return direccion;
    }
}
