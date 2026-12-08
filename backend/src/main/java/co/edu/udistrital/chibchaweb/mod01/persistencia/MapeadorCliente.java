package co.edu.udistrital.chibchaweb.mod01.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.CriterioBusquedaCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorCliente implements RepositorioCliente {

    private final ClienteJpa clienteJpa;

    public MapeadorCliente(ClienteJpa clienteJpa) {
        this.clienteJpa = clienteJpa;
    }

    @Override
    public Cliente guardar(Cliente cliente) {
        return clienteJpa.save(cliente);
    }

    @Override
    public Cliente actualizar(Cliente cliente) {
        return clienteJpa.save(cliente);
    }

    @Override
    public Optional<Cliente> buscarPorId(Integer id) {
        return clienteJpa.buscarPorId(id);
    }

    @Override
    public Optional<Cliente> buscarPorIdParaActualizar(Integer id) {
        return clienteJpa.buscarPorIdParaActualizar(id);
    }

    @Override
    public Optional<Cliente> buscarPorDocumento(TipoDocumento tipoDocumento, String numeroDocumento) {
        return clienteJpa.buscarPorDocumento(tipoDocumento, numeroDocumento);
    }

    @Override
    public List<Cliente> buscarPorCriterio(CriterioBusquedaCliente criterio) {
        Specification<Cliente> filtros = (raiz, consulta, constructor) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (criterio.getNumeroDocumento() != null) {
                condiciones.add(constructor.equal(raiz.get("numeroDocumento"), criterio.getNumeroDocumento()));
            }
            if (criterio.getNombre() != null) {
                String patron = "%" + escapar(criterio.getNombre().toLowerCase()) + "%";
                Expression<String> nombreCompleto = constructor.concat(
                        constructor.concat(raiz.<String>get("nombres"), " "), raiz.<String>get("apellidos"));
                condiciones.add(constructor.like(constructor.lower(nombreCompleto), patron, '\\'));
            }
            if (criterio.getCorreo() != null) {
                String patron = "%" + escapar(criterio.getCorreo().toLowerCase()) + "%";
                condiciones.add(constructor.like(constructor.lower(raiz.<String>get("correo")), patron, '\\'));
            }
            if (criterio.getSoloDirectos()) {
                condiciones.add(constructor.isNull(raiz.get("idDistribuidor")));
            }
            if (criterio.getCodigoPais() != null) {
                condiciones.add(constructor.equal(raiz.get("direccion").get("codigoPais"), criterio.getCodigoPais()));
            }
            if (criterio.getEstado() != null) {
                condiciones.add(constructor.equal(raiz.get("estado"), criterio.getEstado()));
            }
            if (criterio.getIdDistribuidor() != null) {
                condiciones.add(constructor.equal(raiz.get("idDistribuidor"), criterio.getIdDistribuidor()));
            }
            return constructor.and(condiciones.toArray(new Predicate[0]));
        };
        PageRequest pagina = PageRequest.of(criterio.getPagina() - 1, criterio.getTamanioPagina(), Sort.by("id"));
        return clienteJpa.findAll(filtros, pagina).getContent();
    }

    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
