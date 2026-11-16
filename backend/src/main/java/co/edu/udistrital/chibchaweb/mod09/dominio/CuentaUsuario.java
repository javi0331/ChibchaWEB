package co.edu.udistrital.chibchaweb.mod09.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.Contratante;
import co.edu.udistrital.chibchaweb.mod02.dominio.empleados.Empleado;
import co.edu.udistrital.chibchaweb.trv01.FechaHora;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "cuenta_usuario")
public class CuentaUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 254)
    private String nombreUsuario;

    @Column(nullable = false, length = 255)
    private String hashContrasenia;

    @Column(nullable = false, length = 64)
    private String sal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCuenta estado;

    @Column(nullable = false)
    private Integer intentosFallidos;

    private FechaHora fechaUltimoAcceso;

    @OneToOne
    @JoinColumn(name = "id_titular_contratante", unique = true)
    private Contratante titularContratante;

    @OneToOne
    @JoinColumn(name = "id_titular_empleado", unique = true)
    private Empleado titularEmpleado;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "cuenta_rol",
            joinColumns = @JoinColumn(name = "id_cuenta"),
            inverseJoinColumns = @JoinColumn(name = "id_rol"))
    private Set<Rol> roles = new LinkedHashSet<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "id_cuenta", nullable = false)
    private List<Sesion> sesiones = new ArrayList<>();

    protected CuentaUsuario() {
    }

    public CuentaUsuario(String nombreUsuario, String hashContrasenia, String sal, Rol rol) {
        this.nombreUsuario = nombreUsuario.toLowerCase();
        this.hashContrasenia = hashContrasenia;
        this.sal = sal;
        this.estado = EstadoCuenta.ACTIVA;
        this.intentosFallidos = 0;
        agregarRol(rol);
    }

    public void vincularContratante(Contratante contratante) {
        if (titularEmpleado != null) {
            throw new IllegalStateException("La cuenta ya pertenece a un empleado.");
        }
        this.titularContratante = contratante;
    }

    public void vincularEmpleado(Empleado empleado) {
        if (titularContratante != null) {
            throw new IllegalStateException("La cuenta ya pertenece a un contratante.");
        }
        this.titularEmpleado = empleado;
    }

    public Boolean coincideContrasenia(String hashCalculado) {
        return hashCalculado != null && MessageDigest.isEqual(
                hashContrasenia.getBytes(StandardCharsets.UTF_8), hashCalculado.getBytes(StandardCharsets.UTF_8));
    }

    public void registrarIntentoFallido(Integer intentosMaximos) {
        intentosFallidos = intentosFallidos + 1;
        if (intentosFallidos >= intentosMaximos) {
            estado = EstadoCuenta.BLOQUEADA;
        }
    }

    public Sesion iniciarSesion(String identificador, FechaHora inicio, FechaHora vencimiento) {
        if (estado != EstadoCuenta.ACTIVA) {
            throw new IllegalStateException("Solo una cuenta ACTIVA puede iniciar sesion.");
        }
        Sesion sesion = new Sesion(identificador, inicio, vencimiento);
        sesiones.add(sesion);
        intentosFallidos = 0;
        fechaUltimoAcceso = inicio;
        return sesion;
    }

    public void cerrarSesion(String identificador, FechaHora fecha) {
        sesiones.stream()
                .filter(s -> s.getIdentificador().equals(identificador))
                .findFirst()
                .ifPresent(s -> s.cerrar(fecha));
    }

    public Boolean tienePermiso(String codigo) {
        return roles.stream().anyMatch(r -> r.tienePermiso(codigo));
    }

    public void agregarRol(Rol rol) {
        roles.add(rol);
    }

    public void retirarRol(Integer idRol) {
        roles.removeIf(r -> r.getId().equals(idRol));
    }

    public Integer getId() {
        return id;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getHashContrasenia() {
        return hashContrasenia;
    }

    public String getSal() {
        return sal;
    }

    public EstadoCuenta getEstado() {
        return estado;
    }

    public Integer getIntentosFallidos() {
        return intentosFallidos;
    }

    public FechaHora getFechaUltimoAcceso() {
        return fechaUltimoAcceso;
    }

    public Contratante getTitularContratante() {
        return titularContratante;
    }

    public Empleado getTitularEmpleado() {
        return titularEmpleado;
    }

    public Set<Rol> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    public List<Sesion> getSesiones() {
        return Collections.unmodifiableList(sesiones);
    }
}
