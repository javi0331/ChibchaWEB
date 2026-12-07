package co.edu.udistrital.chibchaweb.mod01.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ClienteJpa extends Repository<Cliente, Integer>, JpaSpecificationExecutor<Cliente> {

    Cliente save(Cliente cliente);

    @Query("select c from Cliente c where c.id = :id")
    Optional<Cliente> buscarPorId(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Cliente c where c.id = :id")
    Optional<Cliente> buscarPorIdParaActualizar(@Param("id") Integer id);

    @Query("select c from Cliente c where c.tipoDocumento = :tipoDocumento and c.numeroDocumento = :numeroDocumento")
    Optional<Cliente> buscarPorDocumento(@Param("tipoDocumento") TipoDocumento tipoDocumento,
                                         @Param("numeroDocumento") String numeroDocumento);
}
