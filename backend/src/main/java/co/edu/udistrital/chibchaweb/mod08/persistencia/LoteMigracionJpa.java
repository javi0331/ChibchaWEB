package co.edu.udistrital.chibchaweb.mod08.persistencia;

import co.edu.udistrital.chibchaweb.mod08.dominio.EstadoLote;
import co.edu.udistrital.chibchaweb.mod08.dominio.LoteMigracion;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface LoteMigracionJpa extends Repository<LoteMigracion, Integer> {

    LoteMigracion save(LoteMigracion lote);

    @Query("select l from LoteMigracion l where l.id = :id")
    Optional<LoteMigracion> buscarPorId(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LoteMigracion l where l.id = :id")
    Optional<LoteMigracion> buscarPorIdParaActualizar(@Param("id") Integer id);

    @Query("select l from LoteMigracion l where l.estado = :estado order by l.id")
    List<LoteMigracion> listarPorEstado(@Param("estado") EstadoLote estado);
}
