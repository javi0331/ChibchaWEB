package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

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

    public void retirarMedioPago(Integer idMedioPago) {
        MedioPago medio = mediosPago.stream()
                .filter(m -> m.getId() != null && m.getId().equals(idMedioPago))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("El medio de pago no existe."));
        if (estaActivo() && mediosPago.size() == 1) {
            throw new IllegalStateException("No puedes retirar el único medio de pago de un perfil activo.");
        }
        mediosPago.remove(medio);
    }

    public Optional<MedioPago> obtenerMedioPagoVigente() {
        return mediosPago.stream().filter(MedioPago::esValido).findFirst();
    }

    private void incorporarMedioPago(MedioPago medioPago) {
        medioPago.asignarTitular(this);
        mediosPago.add(medioPago);
    }

    public void darDeBaja() {
        if (!estaActivo()) {
            throw new IllegalStateException("El perfil ya está dado de baja.");
        }
        this.estado = EstadoContratante.INACTIVO;
        this.mediosPago.clear();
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
