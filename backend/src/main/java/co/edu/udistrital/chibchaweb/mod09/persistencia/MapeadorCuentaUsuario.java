package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public class MapeadorCuentaUsuario implements RepositorioCuentaUsuario {

    private final CuentaUsuarioJpa cuentaUsuarioJpa;

    public MapeadorCuentaUsuario(CuentaUsuarioJpa cuentaUsuarioJpa) {
        this.cuentaUsuarioJpa = cuentaUsuarioJpa;
    }

    @Override
    public CuentaUsuario guardar(CuentaUsuario cuenta) {
        return cuentaUsuarioJpa.save(cuenta);
    }

    @Override
    public CuentaUsuario actualizar(CuentaUsuario cuenta) {
        return cuentaUsuarioJpa.save(cuenta);
    }

    @Override
    public Optional<CuentaUsuario> buscarPorId(Integer id) {
        return cuentaUsuarioJpa.buscarPorId(id);
    }

    @Override
    public Optional<CuentaUsuario> buscarPorNombreUsuario(String nombreUsuario) {
        return cuentaUsuarioJpa.buscarPorNombreUsuario(nombreUsuario);
    }

    @Override
    public Optional<CuentaUsuario> buscarPorNombreUsuarioConBloqueo(String nombreUsuario) {
        return cuentaUsuarioJpa.buscarPorNombreUsuarioConBloqueo(nombreUsuario);
    }

    @Override
    public Integer eliminarSesionesInactivas(FechaHora fecha) {
        return cuentaUsuarioJpa.eliminarSesionesInactivas(fecha);
    }

    @Override
    public Integer eliminarTokensInactivos(FechaHora fecha) {
        return cuentaUsuarioJpa.eliminarTokensInactivos(fecha);
    }

    @Override
    public Optional<CuentaUsuario> buscarPorTitular(Integer idTitular, TipoTitular tipoTitular) {
        return tipoTitular == TipoTitular.CONTRATANTE
                ? cuentaUsuarioJpa.buscarPorContratante(idTitular)
                : cuentaUsuarioJpa.buscarPorEmpleado(idTitular);
    }

    @Override
    public Optional<CuentaUsuario> buscarPorSesion(String identificador) {
        return cuentaUsuarioJpa.buscarPorSesion(identificador);
    }

    @Override
    public Optional<CuentaUsuario> buscarPorToken(String valorHash) {
        return cuentaUsuarioJpa.buscarPorToken(valorHash);
    }

    @Override
    public Optional<CuentaUsuario> buscarPorTokenConBloqueo(String valorHash) {
        return cuentaUsuarioJpa.buscarPorTokenConBloqueo(valorHash);
    }
}
