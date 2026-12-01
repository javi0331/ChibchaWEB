package co.edu.udistrital.chibchaweb.mod09.servicio;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.EstadoCuenta;
import co.edu.udistrital.chibchaweb.mod09.dominio.Sesion;
import co.edu.udistrital.chibchaweb.mod09.repositorio.FuncionHash;
import co.edu.udistrital.chibchaweb.mod09.repositorio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod01.persistencia.ConvertidorFechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;

@Service
public class ServicioAutenticacionImpl implements ServicioAutenticacion {

    private static final int BYTES_IDENTIFICADOR = 32;

    private final RepositorioCuentaUsuario repositorioCuenta;
    private final FuncionHash funcionHash;
    private final Integer duracionSesionMinutos;
    private final Integer intentosMaximos;
    private final ConvertidorFechaHora convertidorFechaHora = new ConvertidorFechaHora();
    private final SecureRandom aleatorio = new SecureRandom();
    private final String salSenuelo;

    public ServicioAutenticacionImpl(RepositorioCuentaUsuario repositorioCuenta, FuncionHash funcionHash,
                                     @Value("${chibchaweb.sesion.duracion-minutos}") Integer duracionSesionMinutos,
                                     @Value("${chibchaweb.acceso.intentos-maximos}") Integer intentosMaximos) {
        this.repositorioCuenta = repositorioCuenta;
        this.funcionHash = funcionHash;
        this.duracionSesionMinutos = duracionSesionMinutos;
        this.intentosMaximos = intentosMaximos;
        this.salSenuelo = funcionHash.generarSal();
    }

    @Override
    @Transactional(noRollbackFor = ExcepcionAutenticacion.class)
    public Sesion autenticar(String nombreUsuario, String contrasenia) {
        Optional<CuentaUsuario> encontrada = repositorioCuenta.buscarPorNombreUsuario(nombreUsuario.trim());
        if (encontrada.isEmpty()) {
            funcionHash.calcular(contrasenia, salSenuelo);
            throw new ExcepcionAutenticacion(ExcepcionAutenticacion.CREDENCIALES_INCORRECTAS);
        }
        CuentaUsuario cuenta = encontrada.get();
        if (cuenta.getEstado() == EstadoCuenta.BLOQUEADA) {
            throw new ExcepcionAutenticacion(ExcepcionAutenticacion.CUENTA_BLOQUEADA);
        }
        if (cuenta.getEstado() == EstadoCuenta.INACTIVA) {
            throw new ExcepcionAutenticacion(ExcepcionAutenticacion.CUENTA_INACTIVA);
        }
        if (!cuenta.coincideContrasenia(funcionHash.calcular(contrasenia, cuenta.getSal()))) {
            cuenta.registrarIntentoFallido(intentosMaximos);
            repositorioCuenta.actualizar(cuenta);
            throw new ExcepcionAutenticacion(cuenta.getEstado() == EstadoCuenta.BLOQUEADA
                    ? ExcepcionAutenticacion.CUENTA_BLOQUEADA
                    : ExcepcionAutenticacion.CREDENCIALES_INCORRECTAS);
        }
        FechaHora inicio = ahora();
        Sesion sesion = cuenta.iniciarSesion(generarIdentificador(), inicio, inicio.sumarMinutos(duracionSesionMinutos));
        repositorioCuenta.actualizar(cuenta);
        return sesion;
    }

    @Override
    @Transactional
    public void cerrarSesion(String identificadorSesion) {
        repositorioCuenta.buscarPorSesion(identificadorSesion).ifPresent(cuenta -> {
            cuenta.cerrarSesion(identificadorSesion, ahora());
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
        FechaHora momento = ahora();
        return repositorioCuenta.buscarPorSesion(identificadorSesion)
                .filter(c -> c.getEstado() == EstadoCuenta.ACTIVA)
                .filter(c -> c.getSesiones().stream().anyMatch(s ->
                        s.getIdentificador().equals(identificadorSesion) && s.estaActiva(momento)));
    }

    private FechaHora ahora() {
        return convertidorFechaHora.convertirAAtributo(OffsetDateTime.now(ZoneOffset.UTC));
    }

    private String generarIdentificador() {
        byte[] bytes = new byte[BYTES_IDENTIFICADOR];
        aleatorio.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
