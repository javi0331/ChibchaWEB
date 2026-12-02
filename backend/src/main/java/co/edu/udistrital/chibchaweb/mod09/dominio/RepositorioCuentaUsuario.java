package co.edu.udistrital.chibchaweb.mod09.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import java.util.Optional;

public interface RepositorioCuentaUsuario {

    CuentaUsuario guardar(CuentaUsuario cuenta);

    CuentaUsuario actualizar(CuentaUsuario cuenta);

    Optional<CuentaUsuario> buscarPorId(Integer id);

    Optional<CuentaUsuario> buscarPorNombreUsuario(String nombreUsuario);

    Optional<CuentaUsuario> buscarPorNombreUsuarioConBloqueo(String nombreUsuario);

    Optional<CuentaUsuario> buscarPorTitular(Integer idTitular, TipoTitular tipoTitular);

    Optional<CuentaUsuario> buscarPorSesion(String identificador);

    Optional<CuentaUsuario> buscarPorToken(String valorHash);

    Optional<CuentaUsuario> buscarPorTokenConBloqueo(String valorHash);

    Integer eliminarSesionesInactivas(FechaHora fecha);

    Integer eliminarTokensInactivos(FechaHora fecha);
}
