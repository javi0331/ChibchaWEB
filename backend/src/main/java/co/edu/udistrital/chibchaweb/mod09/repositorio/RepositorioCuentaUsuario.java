package co.edu.udistrital.chibchaweb.mod09.repositorio;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface RepositorioCuentaUsuario extends Repository<CuentaUsuario, Integer> {

    CuentaUsuario save(CuentaUsuario cuenta);

    default CuentaUsuario guardar(CuentaUsuario cuenta) {
        return save(cuenta);
    }

    default CuentaUsuario actualizar(CuentaUsuario cuenta) {
        return save(cuenta);
    }

    @Query("select c from CuentaUsuario c where c.id = :id")
    Optional<CuentaUsuario> buscarPorId(@Param("id") Integer id);

    @Query("select c from CuentaUsuario c where c.nombreUsuario = lower(:nombreUsuario)")
    Optional<CuentaUsuario> buscarPorNombreUsuario(@Param("nombreUsuario") String nombreUsuario);

    @Query("select c from CuentaUsuario c join c.sesiones s where s.identificador = :identificador")
    Optional<CuentaUsuario> buscarPorSesion(@Param("identificador") String identificador);
}
