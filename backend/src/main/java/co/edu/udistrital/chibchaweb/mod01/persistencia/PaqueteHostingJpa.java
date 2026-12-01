package co.edu.udistrital.chibchaweb.mod01.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PaqueteHostingJpa extends Repository<PaqueteHosting, Integer> {

    PaqueteHosting save(PaqueteHosting paquete);

    @Query("select p from PaqueteHosting p where p.id = :id")
    Optional<PaqueteHosting> buscarPorId(@Param("id") Integer id);

    @Query("select p from PaqueteHosting p where p.activo = true order by p.nombre")
    List<PaqueteHosting> listarActivos();
}
