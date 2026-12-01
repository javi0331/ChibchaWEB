package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPlanPago;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ServicioCatalogoImpl implements ServicioCatalogo {

    private final RepositorioPaqueteHosting repositorioPaquete;
    private final RepositorioPlanPago repositorioPlan;

    public ServicioCatalogoImpl(RepositorioPaqueteHosting repositorioPaquete, RepositorioPlanPago repositorioPlan) {
        this.repositorioPaquete = repositorioPaquete;
        this.repositorioPlan = repositorioPlan;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaqueteHosting> listarPaquetesActivos() {
        return repositorioPaquete.listarActivos();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanPago> listarPlanesActivos() {
        return repositorioPlan.listarActivos();
    }
}
