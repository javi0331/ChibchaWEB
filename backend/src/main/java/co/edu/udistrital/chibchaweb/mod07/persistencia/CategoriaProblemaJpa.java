package co.edu.udistrital.chibchaweb.mod07.persistencia;

import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CategoriaProblemaJpa extends Repository<CategoriaProblema, Integer> {

    CategoriaProblema save(CategoriaProblema categoria);

    @Query("select c from CategoriaProblema c where c.id = :id")
    Optional<CategoriaProblema> buscarPorId(@Param("id") Integer id);

    @Query("select c from CategoriaProblema c where c.activa = true order by c.nombre")
    List<CategoriaProblema> listarActivas();
}
