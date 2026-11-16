package co.edu.udistrital.chibchaweb.mod05.repositorio;

import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RepositorioRegistrador extends Repository<Registrador, Integer> {

    Registrador save(Registrador registrador);

    default Registrador guardar(Registrador registrador) {
        return save(registrador);
    }

    default Registrador actualizar(Registrador registrador) {
        return save(registrador);
    }

    @Query("select r from Registrador r where r.id = :id")
    Optional<Registrador> buscarPorId(@Param("id") Integer id);

    @Query("select r from Registrador r where r.activo = true order by r.nombre")
    List<Registrador> listarActivos();
}
