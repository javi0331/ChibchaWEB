package co.edu.udistrital.chibchaweb.mod09.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.EstadoCuenta;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import co.edu.udistrital.chibchaweb.mod09.dominio.Sesion;
import co.edu.udistrital.chibchaweb.mod09.repositorio.FuncionHash;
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
    private final SecureRandom aleatorio = new SecureRandom();
    private final String salSenuelo;

    public ServicioAutenticacionImpl(RepositorioCuentaUsuario repositorioCuenta, FuncionHash funcionHash,
                                     PlatformTransactionManager gestorTransacciones,
                                     @Value("${chibchaweb.sesion.duracion-panel-minutos}") Integer duracionPanelMinutos,
                                     @Value("${chibchaweb.sesion.duracion-portal-minutos}") Integer duracionPortalMinutos,
                                     @Value("${chibchaweb.acceso.intentos-maximos}") Integer intentosMaximos) {
        this.repositorioCuenta = repositorioCuenta;
        this.funcionHash = funcionHash;
        this.transaccionLectura = new TransactionTemplate(gestorTransacciones);
        this.transaccionLectura.setReadOnly(true);
        this.transaccionEscritura = new TransactionTemplate(gestorTransacciones);
        this.duracionPanelMinutos = duracionPanelMinutos;
        this.duracionPortalMinutos = duracionPortalMinutos;
        this.intentosMaximos = intentosMaximos;
        this.salSenuelo = funcionHash.generarSal();
    }

    @Override
    public Optional<Sesion> autenticar(String nombreUsuario, String contrasenia) {
        String usuario = nombreUsuario == null ? "" : nombreUsuario.trim();
        String clave = contrasenia == null ? "" : contrasenia;
        Optional<String> salCuenta = transaccionLectura.execute(
                estado -> repositorioCuenta.buscarPorNombreUsuario(usuario).map(CuentaUsuario::getSal));
        String hashCalculado = funcionHash.calcular(clave, salCuenta.orElse(salSenuelo));
        if (salCuenta.isEmpty()) {
            return Optional.empty();
        }
        return transaccionEscritura.execute(estado -> abrirSesion(usuario, hashCalculado));
    }

    private Optional<Sesion> abrirSesion(String usuario, String hashCalculado) {
        Optional<CuentaUsuario> encontrada = repositorioCuenta.buscarPorNombreUsuarioConBloqueo(usuario);
        if (encontrada.isEmpty() || encontrada.get().getEstado() != EstadoCuenta.ACTIVA) {
            return Optional.empty();
        }
        CuentaUsuario cuenta = encontrada.get();
        if (!cuenta.coincideContrasenia(hashCalculado)) {
            cuenta.registrarIntentoFallido(intentosMaximos);
            repositorioCuenta.actualizar(cuenta);
            return Optional.empty();
        }
        String token = generarToken();
        FechaHora inicio = ahora();
        FechaHora vencimiento = inicio.sumarMinutos(duracionMinutos(cuenta));
        cuenta.iniciarSesion(huella(token), inicio, vencimiento);
        repositorioCuenta.actualizar(cuenta);
        return Optional.of(new Sesion(token, inicio, vencimiento));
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

    @Scheduled(fixedDelayString = "${chibchaweb.sesion.purga-intervalo-minutos}",
            initialDelayString = "${chibchaweb.sesion.purga-intervalo-minutos}", timeUnit = TimeUnit.MINUTES)
    @Transactional
    public Integer purgarSesiones() {
        return repositorioCuenta.eliminarSesionesInactivas(ahora());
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
