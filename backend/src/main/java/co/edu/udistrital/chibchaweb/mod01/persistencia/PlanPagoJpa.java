package co.edu.udistrital.chibchaweb.mod01.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PlanPagoJpa extends Repository<PlanPago, Integer> {

    PlanPago save(PlanPago plan);

    @Query("select p from PlanPago p where p.id = :id")
    Optional<PlanPago> buscarPorId(@Param("id") Integer id);

    @Query("select p from PlanPago p where p.activo = true order by p.mesesPeriodo")
    List<PlanPago> listarActivos();
}
