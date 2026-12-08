package co.edu.udistrital.chibchaweb.mod09.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.EstadoCuenta;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import co.edu.udistrital.chibchaweb.mod09.dominio.Sesion;
import co.edu.udistrital.chibchaweb.mod09.dominio.TokenRecuperacion;
import co.edu.udistrital.chibchaweb.mod09.dominio.FuncionHash;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
public class ServicioAutenticacionImpl implements ServicioAutenticacion {

    private static final int BYTES_IDENTIFICADOR = 32;
    private static final int PROFUNDIDAD_MAXIMA_ROLES = 16;
    private static final String ROL_RAIZ_PANEL = "EMPLEADO";

    private final RepositorioCuentaUsuario repositorioCuenta;
    private final FuncionHash funcionHash;
    private final TransactionTemplate transaccionLectura;
    private final TransactionTemplate transaccionEscritura;
    private final Integer duracionPanelMinutos;
    private final Integer duracionPortalMinutos;
    private final Integer intentosMaximos;
    private final Integer bloqueoMinutos;
    private final Integer vigenciaRecuperacionMinutos;
    private final String enlaceRecuperacionBase;
    private final Boolean mostrarEnlace;
    private final SecureRandom aleatorio = new SecureRandom();
    private final String salSenuelo;

    public ServicioAutenticacionImpl(RepositorioCuentaUsuario repositorioCuenta, FuncionHash funcionHash,
                                     PlatformTransactionManager gestorTransacciones,
                                     @Value("${chibchaweb.sesion.duracion-panel-minutos}") Integer duracionPanelMinutos,
                                     @Value("${chibchaweb.sesion.duracion-portal-minutos}") Integer duracionPortalMinutos,
                                     @Value("${chibchaweb.acceso.intentos-maximos}") Integer intentosMaximos,
                                     @Value("${chibchaweb.acceso.bloqueo-minutos:15}") Integer bloqueoMinutos,
                                     @Value("${chibchaweb.recuperacion.vigencia-minutos}") Integer vigenciaRecuperacionMinutos,
                                     @Value("${chibchaweb.recuperacion.enlace-base}") String enlaceRecuperacionBase,
                                     @Value("${chibchaweb.recuperacion.mostrar-enlace:false}") Boolean mostrarEnlace) {
        this.repositorioCuenta = repositorioCuenta;
        this.funcionHash = funcionHash;
        this.transaccionLectura = new TransactionTemplate(gestorTransacciones);
        this.transaccionLectura.setReadOnly(true);
        this.transaccionEscritura = new TransactionTemplate(gestorTransacciones);
        this.duracionPanelMinutos = duracionPanelMinutos;
        this.duracionPortalMinutos = duracionPortalMinutos;
        this.intentosMaximos = intentosMaximos;
        this.bloqueoMinutos = bloqueoMinutos;
        this.vigenciaRecuperacionMinutos = vigenciaRecuperacionMinutos;
        this.enlaceRecuperacionBase = enlaceRecuperacionBase;
        this.mostrarEnlace = mostrarEnlace;
        this.salSenuelo = funcionHash.generarSal();
    }

    @Override
    public Optional<Sesion> autenticar(String nombreUsuario, String contrasenia) {
        String usuario = nombreUsuario == null ? "" : nombreUsuario.trim();
        String clave = contrasenia == null ? "" : contrasenia;
        Optional<CuentaUsuario> encontrada = transaccionLectura.execute(
                estado -> repositorioCuenta.buscarPorNombreUsuario(usuario));
        String hashCalculado = funcionHash.calcular(clave, encontrada.map(CuentaUsuario::getSal).orElse(salSenuelo));
        if (encontrada.isEmpty()) {
            return Optional.empty();
        }
        if (encontrada.get().getEstado() != EstadoCuenta.ACTIVA && !bloqueoVencido(encontrada.get())) {
            if (encontrada.get().getEstado() == EstadoCuenta.BLOQUEADA && encontrada.get().getFechaBloqueo() != null) {
                throw new ExcepcionAutenticacion(ExcepcionAutenticacion.CUENTA_BLOQUEADA);
            }
            return Optional.empty();
        }
        ResultadoApertura resultado = transaccionEscritura.execute(estado -> abrirSesion(usuario, hashCalculado));
        if (resultado.bloqueada()) {
            throw new ExcepcionAutenticacion(ExcepcionAutenticacion.CUENTA_BLOQUEADA);
        }
        return resultado.sesion();
    }

    private record ResultadoApertura(Optional<Sesion> sesion, boolean bloqueada) {
    }

    private ResultadoApertura abrirSesion(String usuario, String hashCalculado) {
        Optional<CuentaUsuario> encontrada = repositorioCuenta.buscarPorNombreUsuarioConBloqueo(usuario);
        if (encontrada.isEmpty()) {
            return new ResultadoApertura(Optional.empty(), false);
        }
        CuentaUsuario cuenta = encontrada.get();
        cuenta.desbloquearSiVencido(ahora(), bloqueoMinutos);
        if (cuenta.getEstado() != EstadoCuenta.ACTIVA) {
            return new ResultadoApertura(Optional.empty(), estaBloqueadaConFecha(cuenta));
        }
        if (!cuenta.coincideContrasenia(hashCalculado)) {
            cuenta.registrarIntentoFallido(intentosMaximos);
            repositorioCuenta.actualizar(cuenta);
            return new ResultadoApertura(Optional.empty(), estaBloqueadaConFecha(cuenta));
        }
        String token = generarToken();
        FechaHora inicio = ahora();
        FechaHora vencimiento = inicio.sumarMinutos(duracionMinutos(cuenta));
        cuenta.iniciarSesion(huella(token), inicio, vencimiento);
        repositorioCuenta.actualizar(cuenta);
        return new ResultadoApertura(Optional.of(new Sesion(token, inicio, vencimiento)), false);
    }

    private boolean estaBloqueadaConFecha(CuentaUsuario cuenta) {
        return cuenta.getEstado() == EstadoCuenta.BLOQUEADA && cuenta.getFechaBloqueo() != null;
    }

    private boolean bloqueoVencido(CuentaUsuario cuenta) {
        return cuenta.getEstado() == EstadoCuenta.BLOQUEADA && cuenta.getFechaBloqueo() != null
                && !ahora().esAnterior(cuenta.getFechaBloqueo().sumarMinutos(bloqueoMinutos));
    }

    @Override
    @Transactional
    public void cerrarSesion(String identificadorSesion) {
        if (identificadorSesion == null) {
            return;
        }
        String huella = huella(identificadorSesion);
        repositorioCuenta.buscarPorSesion(huella).ifPresent(cuenta -> {
            cuenta.cerrarSesion(huella, ahora());
            repositorioCuenta.actualizar(cuenta);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Boolean verificarPermiso(String identificadorSesion, String codigoPermiso) {
        return consultarSesion(identificadorSesion).map(c -> c.tienePermiso(codigoPermiso)).orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CuentaUsuario> consultarSesion(String identificadorSesion) {
        if (identificadorSesion == null || identificadorSesion.isBlank()) {
            return Optional.empty();
        }
        String huella = huella(identificadorSesion);
        FechaHora momento = ahora();
        return repositorioCuenta.buscarPorSesion(huella)
                .filter(c -> c.getEstado() == EstadoCuenta.ACTIVA)
                .filter(c -> c.getSesiones().stream().anyMatch(s ->
                        s.getIdentificador().equals(huella) && s.estaActiva(momento)));
    }

    @Override
    public Optional<String> solicitarRecuperacion(String nombreUsuario) {
        String usuario = nombreUsuario == null ? "" : nombreUsuario.trim();
        if (!mostrarEnlace) {
            return Optional.empty();
        }
        Optional<String> real = usuario.isEmpty() ? Optional.empty()
                : transaccionEscritura.execute(estado -> emitirTokenRecuperacion(usuario));
        return Optional.of(real.orElseGet(this::enlaceSenuelo));
    }

    private Optional<String> emitirTokenRecuperacion(String usuario) {
        Optional<CuentaUsuario> encontrada = repositorioCuenta.buscarPorNombreUsuarioConBloqueo(usuario)
                .filter(c -> c.getEstado() != EstadoCuenta.INACTIVA)
                .filter(c -> !esDelPanel(c));
        if (encontrada.isEmpty() || enEnfriamiento(encontrada.get())) {
            return Optional.empty();
        }
        CuentaUsuario cuenta = encontrada.get();
        String valor = generarToken();
        cuenta.agregarToken(new TokenRecuperacion(huella(valor), ahora().sumarMinutos(vigenciaRecuperacionMinutos)));
        repositorioCuenta.actualizar(cuenta);
        return Optional.of(enlaceRecuperacionBase + "#token=" + valor);
    }

    private String enlaceSenuelo() {
        String valor = generarToken();
        huella(valor);
        return enlaceRecuperacionBase + "#token=" + valor;
    }

    private boolean enEnfriamiento(CuentaUsuario cuenta) {
        FechaHora limite = ahora().sumarMinutos(vigenciaRecuperacionMinutos - 1);
        return cuenta.getTokens().stream()
                .anyMatch(t -> !t.getUsado() && limite.esAnterior(t.getFechaExpiracion()));
    }

    @Override
    public void restablecerContrasenia(String token, String nuevaContrasenia) {
        ServicioControlAccesoImpl.validarContrasenia(nuevaContrasenia);
        String valor = token == null ? "" : token.trim();
        if (valor.isEmpty()) {
            throw new IllegalArgumentException(ExcepcionAutenticacion.ENLACE_INVALIDO);
        }
        String huellaToken = huella(valor);
        transaccionLectura.executeWithoutResult(estado -> verificarTokenVigente(huellaToken));
        String sal = funcionHash.generarSal();
        String hash = funcionHash.calcular(nuevaContrasenia, sal);
        transaccionEscritura.executeWithoutResult(estado -> aplicarRestablecimiento(huellaToken, hash, sal));
    }

    private void verificarTokenVigente(String valorHash) {
        repositorioCuenta.buscarPorToken(valorHash)
                .filter(c -> c.getEstado() != EstadoCuenta.INACTIVA)
                .flatMap(c -> c.obtenerTokenVigente(valorHash, ahora()))
                .orElseThrow(() -> new IllegalArgumentException(ExcepcionAutenticacion.ENLACE_INVALIDO));
    }

    private void aplicarRestablecimiento(String valorHash, String hash, String sal) {
        FechaHora momento = ahora();
        CuentaUsuario cuenta = repositorioCuenta.buscarPorTokenConBloqueo(valorHash)
                .filter(c -> c.getEstado() != EstadoCuenta.INACTIVA)
                .orElseThrow(() -> new IllegalArgumentException(ExcepcionAutenticacion.ENLACE_INVALIDO));
        TokenRecuperacion token = cuenta.obtenerTokenVigente(valorHash, momento)
                .orElseThrow(() -> new IllegalArgumentException(ExcepcionAutenticacion.ENLACE_INVALIDO));
        token.marcarUsado();
        cuenta.cambiarContrasenia(hash, sal);
        List<String> abiertas = cuenta.getSesiones().stream().map(Sesion::getIdentificador).toList();
        abiertas.forEach(identificador -> cuenta.cerrarSesion(identificador, momento));
        repositorioCuenta.actualizar(cuenta);
    }

    @Scheduled(fixedDelayString = "${chibchaweb.sesion.purga-intervalo-minutos}",
            initialDelayString = "${chibchaweb.sesion.purga-intervalo-minutos}", timeUnit = TimeUnit.MINUTES)
    @Transactional
    public Integer purgarSesiones() {
        FechaHora momento = ahora();
        repositorioCuenta.eliminarTokensInactivos(momento);
        return repositorioCuenta.eliminarSesionesInactivas(momento);
    }

    private Integer duracionMinutos(CuentaUsuario cuenta) {
        return esDelPanel(cuenta) ? duracionPanelMinutos : duracionPortalMinutos;
    }

    private static boolean esDelPanel(CuentaUsuario cuenta) {
        for (Rol rol : cuenta.getRoles()) {
            Rol actual = rol;
            for (int nivel = 0; actual != null && nivel < PROFUNDIDAD_MAXIMA_ROLES; nivel++) {
                if (ROL_RAIZ_PANEL.equals(actual.getNombre())) {
                    return true;
                }
                actual = actual.getRolPadre();
            }
        }
        return false;
    }

    private FechaHora ahora() {
        return FechaHora.ahora();
    }

    private String generarToken() {
        byte[] bytes = new byte[BYTES_IDENTIFICADOR];
        aleatorio.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String huella(String token) {
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumen);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no esta disponible.", e);
        }
    }
}
