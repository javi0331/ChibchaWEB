package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import java.util.List;

public interface ServicioCatalogo {

    List<PaqueteHosting> listarPaquetesActivos();

    List<PlanPago> listarPlanesActivos();
}
