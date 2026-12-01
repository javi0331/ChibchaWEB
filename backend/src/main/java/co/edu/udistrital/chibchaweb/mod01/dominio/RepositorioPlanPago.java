package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioPlanPago {

    PlanPago guardar(PlanPago plan);

    PlanPago actualizar(PlanPago plan);

    Optional<PlanPago> buscarPorId(Integer id);

    List<PlanPago> listarActivos();
}
