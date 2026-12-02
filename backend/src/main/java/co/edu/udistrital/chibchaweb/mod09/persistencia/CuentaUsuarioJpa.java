package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CuentaUsuario c where c.nombreUsuario = lower(:nombreUsuario)")
    Optional<CuentaUsuario> buscarPorNombreUsuarioConBloqueo(@Param("nombreUsuario") String nombreUsuario);

    @Query("select c from CuentaUsuario c where c.idTitularContratante = :idTitular")
    Optional<CuentaUsuario> buscarPorContratante(@Param("idTitular") Integer idTitular);

    @Query("select c from CuentaUsuario c where c.idTitularEmpleado = :idTitular")
    Optional<CuentaUsuario> buscarPorEmpleado(@Param("idTitular") Integer idTitular);

    @Query("select c from CuentaUsuario c join c.sesiones s where s.identificador = :identificador")
    Optional<CuentaUsuario> buscarPorSesion(@Param("identificador") String identificador);

    @Query("select c from CuentaUsuario c where exists (select t from c.tokens t where t.valorHash = :valorHash)")
    Optional<CuentaUsuario> buscarPorToken(@Param("valorHash") String valorHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CuentaUsuario c where exists (select t from c.tokens t where t.valorHash = :valorHash)")
    Optional<CuentaUsuario> buscarPorTokenConBloqueo(@Param("valorHash") String valorHash);

    @Modifying
    @Query("delete from Sesion s where s.cierre is not null or s.vencimiento < :fecha")
    int eliminarSesionesInactivas(@Param("fecha") FechaHora fecha);

    @Modifying
    @Query("delete from TokenRecuperacion t where t.usado = true or t.fechaExpiracion < :fecha")
    int eliminarTokensInactivos(@Param("fecha") FechaHora fecha);
}
