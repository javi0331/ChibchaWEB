package co.edu.udistrital.chibchaweb.mod02.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface EmpleadoJpa extends Repository<Empleado, Integer>, JpaSpecificationExecutor<Empleado> {

    Empleado save(Empleado empleado);

    @Query("select e from Empleado e where e.id = :id")
    Optional<Empleado> buscarPorId(@Param("id") Integer id);

    @Query("select e from Empleado e where e.tipoDocumento = :tipoDocumento and e.numeroDocumento = :numeroDocumento")
    Optional<Empleado> buscarPorDocumento(@Param("tipoDocumento") TipoDocumento tipoDocumento,
                                          @Param("numeroDocumento") String numeroDocumento);
}
