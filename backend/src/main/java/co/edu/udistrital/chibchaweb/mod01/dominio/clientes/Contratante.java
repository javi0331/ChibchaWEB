package co.edu.udistrital.chibchaweb.mod01.dominio.clientes;

import co.edu.udistrital.chibchaweb.trv01.Direccion;
import co.edu.udistrital.chibchaweb.trv01.Fecha;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "contratante", uniqueConstraints = @UniqueConstraint(columnNames = {"tipo_documento", "numero_documento"}))
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Contratante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoDocumento tipoDocumento;

    @Column(nullable = false, length = 20)
    private String numeroDocumento;

    @Column(nullable = false, unique = true, length = 254)
    private String correo;

    @Column(nullable = false, length = 16)
    private String telefono;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoContratante estado;

    @Column(nullable = false)
    private Fecha fechaRegistro;

    @Embedded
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
