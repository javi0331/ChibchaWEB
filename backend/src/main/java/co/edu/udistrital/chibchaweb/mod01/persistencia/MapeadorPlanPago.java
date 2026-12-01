package co.edu.udistrital.chibchaweb.mod01.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPlanPago;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorPlanPago implements RepositorioPlanPago {

    private final PlanPagoJpa planPagoJpa;

    public MapeadorPlanPago(PlanPagoJpa planPagoJpa) {
        this.planPagoJpa = planPagoJpa;
    }

    @Override
    public PlanPago guardar(PlanPago plan) {
        return planPagoJpa.save(plan);
    }

    @Override
    public PlanPago actualizar(PlanPago plan) {
        return planPagoJpa.save(plan);
    }

    @Override
    public Optional<PlanPago> buscarPorId(Integer id) {
        return planPagoJpa.buscarPorId(id);
    }

    @Override
    public List<PlanPago> listarActivos() {
        return planPagoJpa.listarActivos();
    }
}
