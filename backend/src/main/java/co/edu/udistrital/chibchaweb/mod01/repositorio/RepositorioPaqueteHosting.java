package co.edu.udistrital.chibchaweb.mod01.repositorio;

import co.edu.udistrital.chibchaweb.mod01.dominio.catalogo.PaqueteHosting;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RepositorioPaqueteHosting extends Repository<PaqueteHosting, Integer> {

    PaqueteHosting save(PaqueteHosting paquete);

    default PaqueteHosting guardar(PaqueteHosting paquete) {
        return save(paquete);
    }

    default PaqueteHosting actualizar(PaqueteHosting paquete) {
        return save(paquete);
    }

    @Query("select p from PaqueteHosting p where p.id = :id")
    Optional<PaqueteHosting> buscarPorId(@Param("id") Integer id);

    @Query("select p from PaqueteHosting p where p.activo = true order by p.nombre")
    List<PaqueteHosting> listarActivos();
}
