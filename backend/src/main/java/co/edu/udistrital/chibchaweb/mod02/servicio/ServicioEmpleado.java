package co.edu.udistrital.chibchaweb.mod02.servicio;

import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaEmpleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import java.util.List;
import java.util.Optional;

public interface ServicioEmpleado {

    Empleado crear(Empleado empleado);

    Optional<Empleado> buscarPorId(Integer idEmpleado);

    List<Empleado> buscar(CriterioBusquedaEmpleado criterio);
}
