package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface RolJpa extends Repository<Rol, Integer> {

    Rol save(Rol rol);

    @Query("select r from Rol r where r.id = :id")
    Optional<Rol> buscarPorId(@Param("id") Integer id);

    @Query("select r from Rol r where r.nombre = :nombre")
    Optional<Rol> buscarPorNombre(@Param("nombre") String nombre);
}
