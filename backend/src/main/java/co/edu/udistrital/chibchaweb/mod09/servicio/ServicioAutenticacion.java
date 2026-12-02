package co.edu.udistrital.chibchaweb.mod09.servicio;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.Sesion;
import java.util.Optional;

public interface ServicioAutenticacion {

    Optional<Sesion> autenticar(String nombreUsuario, String contrasenia);

    void cerrarSesion(String identificadorSesion);

    Boolean verificarPermiso(String identificadorSesion, String codigoPermiso);

    Optional<CuentaUsuario> consultarSesion(String identificadorSesion);

    Optional<String> solicitarRecuperacion(String nombreUsuario);

    void restablecerContrasenia(String token, String nuevaContrasenia);
}
