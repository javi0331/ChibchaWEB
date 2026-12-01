package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Contratante {

    private Integer id;

    private TipoDocumento tipoDocumento;

    private String numeroDocumento;

    private String correo;

    private String telefono;

    private EstadoContratante estado;

    private Fecha fechaRegistro;

    private Direccion direccion;

    private List<MedioPago> mediosPago = new ArrayList<>();

    protected Contratante() {
    }

    protected Contratante(TipoDocumento tipoDocumento, String numeroDocumento, String correo, String telefono,
                          Direccion direccion, MedioPago medioPago) {
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.correo = correo.toLowerCase();
        this.telefono = telefono;
        this.direccion = direccion;
        this.fechaRegistro = FechaHora.ahora().getFecha();
        this.estado = EstadoContratante.ACTIVO;
        if (medioPago != null) {
            incorporarMedioPago(medioPago);
        }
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

    public void agregarMedioPago(MedioPago medioPago) {
        if (medioPago == null || !medioPago.esValido()) {
            return;
        }
        incorporarMedioPago(medioPago);
    }

    private void incorporarMedioPago(MedioPago medioPago) {
        medioPago.asignarTitular(this);
        mediosPago.add(medioPago);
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

    public List<MedioPago> getMediosPago() {
        return Collections.unmodifiableList(mediosPago);
    }
}
