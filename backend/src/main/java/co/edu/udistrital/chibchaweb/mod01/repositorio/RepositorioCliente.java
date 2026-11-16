package co.edu.udistrital.chibchaweb.mod01.repositorio;

import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.TipoDocumento;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface RepositorioCliente extends Repository<Cliente, Integer> {

    Cliente save(Cliente cliente);

    default Cliente guardar(Cliente cliente) {
        return save(cliente);
    }

    default Cliente actualizar(Cliente cliente) {
        return save(cliente);
    }

    @Query("select c from Cliente c where c.id = :id")
    Optional<Cliente> buscarPorId(@Param("id") Integer id);

    @Query("select c from Cliente c where c.tipoDocumento = :tipoDocumento and c.numeroDocumento = :numeroDocumento")
    Optional<Cliente> buscarPorDocumento(@Param("tipoDocumento") TipoDocumento tipoDocumento,
                                         @Param("numeroDocumento") String numeroDocumento);
}
