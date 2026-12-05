package co.edu.udistrital.chibchaweb.mod09.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class CuentaUsuario {

    private Integer id;

    private String nombreUsuario;

    private String hashContrasenia;

    private String sal;

    private EstadoCuenta estado;

    private Integer intentosFallidos;

    private FechaHora fechaUltimoAcceso;

    private FechaHora fechaBloqueo;

    private Integer idTitularContratante;

    private Integer idTitularEmpleado;

    private Set<Rol> roles = new LinkedHashSet<>();

    private List<Sesion> sesiones = new ArrayList<>();

    private List<TokenRecuperacion> tokens = new ArrayList<>();

    protected CuentaUsuario() {
    }

    public CuentaUsuario(String nombreUsuario, String hashContrasenia, String sal, Integer idTitular,
                         TipoTitular tipoTitular, Rol rol) {
        if (idTitular == null || tipoTitular == null || rol == null) {
            throw new IllegalArgumentException("La cuenta necesita titular, tipo de titular y rol.");
        }
        this.nombreUsuario = nombreUsuario.toLowerCase();
        this.hashContrasenia = hashContrasenia;
        this.sal = sal;
        if (tipoTitular == TipoTitular.CONTRATANTE) {
            this.idTitularContratante = idTitular;
        } else {
            this.idTitularEmpleado = idTitular;
        }
        this.estado = EstadoCuenta.ACTIVA;
        this.intentosFallidos = 0;
        agregarRol(rol);
    }

    public Boolean coincideContrasenia(String hashCandidato) {
        return hashCandidato != null && MessageDigest.isEqual(
                hashContrasenia.getBytes(StandardCharsets.UTF_8), hashCandidato.getBytes(StandardCharsets.UTF_8));
    }

    public void registrarIntentoFallido(Integer maximoIntentos) {
        registrarIntentoFallido(maximoIntentos, FechaHora.ahora());
    }

    public void registrarIntentoFallido(Integer maximoIntentos, FechaHora fecha) {
        if (estado != EstadoCuenta.ACTIVA) {
            return;
        }
        intentosFallidos = intentosFallidos + 1;
        if (intentosFallidos >= maximoIntentos) {
            estado = EstadoCuenta.BLOQUEADA;
            fechaBloqueo = fecha;
        }
    }

    public Boolean desbloquearSiVencido(FechaHora fecha, Integer minutosBloqueo) {
        if (estado != EstadoCuenta.BLOQUEADA || fechaBloqueo == null
                || fecha.esAnterior(fechaBloqueo.sumarMinutos(minutosBloqueo))) {
            return false;
        }
        estado = EstadoCuenta.ACTIVA;
        intentosFallidos = 0;
        fechaBloqueo = null;
        return true;
    }

    public Sesion iniciarSesion(String identificador, FechaHora inicio, FechaHora vencimiento) {
        if (estado != EstadoCuenta.ACTIVA) {
            throw new IllegalStateException("Solo una cuenta ACTIVA puede iniciar sesion.");
        }
        Sesion sesion = new Sesion(identificador, inicio, vencimiento);
        sesiones.add(sesion);
        intentosFallidos = 0;
        fechaBloqueo = null;
        fechaUltimoAcceso = inicio;
        return sesion;
    }

    public void cerrarSesion(String identificador, FechaHora fecha) {
        sesiones.stream()
                .filter(s -> s.getIdentificador().equals(identificador))
                .findFirst()
                .ifPresent(s -> s.cerrar(fecha));
    }

    public Boolean tienePermiso(String codigoPermiso) {
        return roles.stream().anyMatch(r -> r.tienePermiso(codigoPermiso));
    }

    public void agregarToken(TokenRecuperacion token) {
        tokens.forEach(TokenRecuperacion::marcarUsado);
        tokens.add(token);
    }

    public Optional<TokenRecuperacion> obtenerTokenVigente(String valorHash, FechaHora fecha) {
        return tokens.stream()
                .filter(t -> t.coincideValor(valorHash) && t.estaVigente(fecha))
                .findFirst();
    }

    public void cambiarContrasenia(String hashContrasenia, String sal) {
        this.hashContrasenia = hashContrasenia;
        this.sal = sal;
        this.intentosFallidos = 0;
        this.fechaBloqueo = null;
        if (estado == EstadoCuenta.BLOQUEADA) {
            estado = EstadoCuenta.ACTIVA;
        }
    }

    public void desactivar() {
        estado = EstadoCuenta.INACTIVA;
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

    public FechaHora getFechaBloqueo() {
        return fechaBloqueo;
    }

    public Integer getIdTitular() {
        return idTitularContratante != null ? idTitularContratante : idTitularEmpleado;
    }

    public TipoTitular getTipoTitular() {
        return idTitularContratante != null ? TipoTitular.CONTRATANTE : TipoTitular.EMPLEADO;
    }

    public Set<Rol> getRoles() {
        return Collections.unmodifiableSet(roles);
    }

    public List<Sesion> getSesiones() {
        return Collections.unmodifiableList(sesiones);
    }

    public List<TokenRecuperacion> getTokens() {
        return Collections.unmodifiableList(tokens);
    }

    public Integer getIdTitularContratante() {
        return idTitularContratante;
    }

    public Integer getIdTitularEmpleado() {
        return idTitularEmpleado;
    }
}
