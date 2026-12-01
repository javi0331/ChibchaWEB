package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface CuentaUsuarioJpa extends Repository<CuentaUsuario, Integer> {

    CuentaUsuario save(CuentaUsuario cuenta);

    @Query("select c from CuentaUsuario c where c.id = :id")
    Optional<CuentaUsuario> buscarPorId(@Param("id") Integer id);

    @Query("select c from CuentaUsuario c where c.nombreUsuario = lower(:nombreUsuario)")
    Optional<CuentaUsuario> buscarPorNombreUsuario(@Param("nombreUsuario") String nombreUsuario);

    @Query("select c from CuentaUsuario c where c.idTitularContratante = :idTitular")
    Optional<CuentaUsuario> buscarPorContratante(@Param("idTitular") Integer idTitular);

    @Query("select c from CuentaUsuario c where c.idTitularEmpleado = :idTitular")
    Optional<CuentaUsuario> buscarPorEmpleado(@Param("idTitular") Integer idTitular);

    @Query("select c from CuentaUsuario c join c.sesiones s where s.identificador = :identificador")
    Optional<CuentaUsuario> buscarPorSesion(@Param("identificador") String identificador);
}
