package co.edu.udistrital.chibchaweb.mod02.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import java.util.List;
import java.util.Optional;

public interface RepositorioEmpleado {

    Empleado guardar(Empleado empleado);

    Empleado actualizar(Empleado empleado);

    Optional<Empleado> buscarPorId(Integer id);

    Optional<Empleado> buscarPorDocumento(TipoDocumento tipo, String numero);

    List<Empleado> buscarPorCriterio(CriterioBusquedaEmpleado criterio);
}
