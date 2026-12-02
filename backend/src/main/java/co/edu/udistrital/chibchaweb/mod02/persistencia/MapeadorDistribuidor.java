package co.edu.udistrital.chibchaweb.mod02.persistencia;

import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioDistribuidor;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorDistribuidor implements RepositorioDistribuidor {

    private final DistribuidorJpa distribuidorJpa;

    public MapeadorDistribuidor(DistribuidorJpa distribuidorJpa) {
        this.distribuidorJpa = distribuidorJpa;
    }

    @Override
    public Distribuidor guardar(Distribuidor distribuidor) {
        return distribuidorJpa.save(distribuidor);
    }

    @Override
    public Distribuidor actualizar(Distribuidor distribuidor) {
        return distribuidorJpa.save(distribuidor);
    }

    @Override
    public Optional<Distribuidor> buscarPorId(Integer id) {
        return distribuidorJpa.buscarPorId(id);
    }

    @Override
    public Optional<Distribuidor> buscarPorNit(String nit) {
        return distribuidorJpa.buscarPorNit(nit);
    }

    @Override
    public Optional<Distribuidor> buscarPorCliente(Integer idCliente) {
        return distribuidorJpa.buscarPorCliente(idCliente);
    }

    @Override
    public List<Distribuidor> buscarPorCriterio(CriterioBusquedaDistribuidor criterio) {
        Specification<Distribuidor> filtros = (raiz, consulta, constructor) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (criterio.getRazonSocial() != null) {
                String patron = "%" + escapar(criterio.getRazonSocial().toLowerCase()) + "%";
                condiciones.add(constructor.like(constructor.lower(raiz.get("razonSocial")), patron, '\\'));
            }
            if (criterio.getNit() != null) {
                condiciones.add(constructor.equal(raiz.get("numeroDocumento"), criterio.getNit()));
            }
            if (criterio.getCodigoPais() != null) {
                condiciones.add(constructor.equal(raiz.get("direccion").get("codigoPais"), criterio.getCodigoPais()));
            }
            if (criterio.getCategoria() != null) {
                condiciones.add(constructor.equal(raiz.get("categoria"), criterio.getCategoria()));
            }
            return constructor.and(condiciones.toArray(new Predicate[0]));
        };
        PageRequest pagina = PageRequest.of(criterio.getPagina() - 1, criterio.getTamanioPagina(), Sort.by("id"));
        return distribuidorJpa.findAll(filtros, pagina).getContent();
    }

    @Override
    public List<Distribuidor> listarActivos() {
        return distribuidorJpa.listarActivos();
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
