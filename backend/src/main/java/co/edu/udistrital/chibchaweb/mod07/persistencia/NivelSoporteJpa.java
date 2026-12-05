package co.edu.udistrital.chibchaweb.mod07.persistencia;

import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface NivelSoporteJpa extends Repository<NivelSoporte, Integer> {

    NivelSoporte save(NivelSoporte nivel);

    @Query("select n from NivelSoporte n where n.id = :id")
    Optional<NivelSoporte> buscarPorId(@Param("id") Integer id);

    @Query("select n from NivelSoporte n order by n.id")
    List<NivelSoporte> listarTodos();
}
