package co.edu.udistrital.chibchaweb.mod08.persistencia;

import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaValidacion;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import java.util.List;

public interface ReglaValidacionJpa extends Repository<ReglaValidacion, Integer> {

    @Query("select r from ReglaValidacion r order by r.id")
    List<ReglaValidacion> listarTodas();
}
