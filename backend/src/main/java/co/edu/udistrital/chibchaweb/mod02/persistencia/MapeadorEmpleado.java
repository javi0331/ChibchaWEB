package co.edu.udistrital.chibchaweb.mod02.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaEmpleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioEmpleado;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorEmpleado implements RepositorioEmpleado {

    private final EmpleadoJpa empleadoJpa;

    public MapeadorEmpleado(EmpleadoJpa empleadoJpa) {
        this.empleadoJpa = empleadoJpa;
    }

    @Override
    public Empleado guardar(Empleado empleado) {
        return empleadoJpa.save(empleado);
    }

    @Override
    public Empleado actualizar(Empleado empleado) {
        return empleadoJpa.save(empleado);
    }

    @Override
    public Optional<Empleado> buscarPorId(Integer id) {
        return empleadoJpa.buscarPorId(id);
    }

    @Override
    public Optional<Empleado> buscarPorDocumento(TipoDocumento tipo, String numero) {
        return empleadoJpa.buscarPorDocumento(tipo, numero);
    }

    @Override
    public List<Empleado> buscarPorCriterio(CriterioBusquedaEmpleado criterio) {
        Specification<Empleado> filtros = (raiz, consulta, constructor) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (criterio.getNumeroDocumento() != null) {
                condiciones.add(constructor.equal(raiz.get("numeroDocumento"), criterio.getNumeroDocumento()));
            }
            if (criterio.getNombre() != null) {
                String patron = "%" + escapar(criterio.getNombre().toLowerCase()) + "%";
                condiciones.add(constructor.or(
                        constructor.like(constructor.lower(raiz.get("nombres")), patron, '\\'),
                        constructor.like(constructor.lower(raiz.get("apellidos")), patron, '\\')));
            }
            if (criterio.getCargo() != null) {
                condiciones.add(constructor.equal(raiz.get("cargo"), criterio.getCargo()));
            }
            if (criterio.getEstado() != null) {
                condiciones.add(constructor.equal(raiz.get("estado"), criterio.getEstado()));
            }
            return constructor.and(condiciones.toArray(new Predicate[0]));
        };
        PageRequest pagina = PageRequest.of(criterio.getPagina() - 1, criterio.getTamanioPagina(), Sort.by("id"));
        return empleadoJpa.findAll(filtros, pagina).getContent();
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
