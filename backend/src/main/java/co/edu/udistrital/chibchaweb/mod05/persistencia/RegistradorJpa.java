package co.edu.udistrital.chibchaweb.mod05.persistencia;

import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RegistradorJpa extends Repository<Registrador, Integer> {

    Registrador save(Registrador registrador);

    @Query("select r from Registrador r where r.id = :id")
    Optional<Registrador> buscarPorId(@Param("id") Integer id);

    @Query("select r from Registrador r where r.activo = true order by r.nombre")
    List<Registrador> listarActivos();
}
