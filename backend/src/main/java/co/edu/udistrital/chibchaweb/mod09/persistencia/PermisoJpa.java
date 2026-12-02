package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod09.dominio.Permiso;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PermisoJpa extends Repository<Permiso, Integer> {

    @Query("select p from Permiso p where p.id = :id")
    Optional<Permiso> buscarPorId(@Param("id") Integer id);

    @Query("select p from Permiso p order by p.modulo, p.codigo")
    List<Permiso> listarTodos();
}
