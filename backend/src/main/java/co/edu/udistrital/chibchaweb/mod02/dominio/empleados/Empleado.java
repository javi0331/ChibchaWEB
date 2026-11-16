package co.edu.udistrital.chibchaweb.mod02.dominio.empleados;

import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.TipoDocumento;
import co.edu.udistrital.chibchaweb.trv01.Fecha;
import jakarta.persistence.Column;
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
@Table(name = "empleado", uniqueConstraints = @UniqueConstraint(columnNames = {"tipo_documento", "numero_documento"}))
@Inheritance(strategy = InheritanceType.JOINED)
public class Empleado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoDocumento tipoDocumento;

    @Column(nullable = false, length = 20)
    private String numeroDocumento;

    @Column(nullable = false, length = 100)
    private String nombres;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(nullable = false, unique = true, length = 254)
    private String correo;

    @Column(nullable = false, length = 16)
    private String telefono;

    @Column(nullable = false, length = 80)
    private String cargo;

    @Column(length = 80)
    private String area;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoEmpleado estado;

    @Column(nullable = false)
    private Fecha fechaIngreso;

    protected Empleado() {
    }

    public Empleado(TipoDocumento tipoDocumento, String numeroDocumento, String nombres, String apellidos,
                    String correo, String telefono, String cargo, Fecha fechaIngreso) {
        this.tipoDocumento = tipoDocumento;
        this.numeroDocumento = numeroDocumento;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.correo = correo.toLowerCase();
        this.telefono = telefono;
        this.cargo = cargo;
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
