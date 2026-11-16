package co.edu.udistrital.chibchaweb.mod02.repositorio;

import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.empleados.Empleado;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface RepositorioEmpleado extends Repository<Empleado, Integer> {

    Empleado save(Empleado empleado);

    default Empleado guardar(Empleado empleado) {
        return save(empleado);
    }

    default Empleado actualizar(Empleado empleado) {
        return save(empleado);
    }

    @Query("select e from Empleado e where e.id = :id")
    Optional<Empleado> buscarPorId(@Param("id") Integer id);

    @Query("select e from Empleado e where e.tipoDocumento = :tipoDocumento and e.numeroDocumento = :numeroDocumento")
    Optional<Empleado> buscarPorDocumento(@Param("tipoDocumento") TipoDocumento tipoDocumento,
                                          @Param("numeroDocumento") String numeroDocumento);
}
