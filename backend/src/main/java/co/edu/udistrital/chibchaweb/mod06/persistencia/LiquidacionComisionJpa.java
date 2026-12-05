package co.edu.udistrital.chibchaweb.mod06.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface LiquidacionComisionJpa extends Repository<LiquidacionComision, Integer> {

    LiquidacionComision save(LiquidacionComision liquidacion);

    @Query("select l from LiquidacionComision l left join fetch l.cheque where l.id = :id")
    Optional<LiquidacionComision> buscarPorId(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LiquidacionComision l where l.id = :id")
    Optional<LiquidacionComision> buscarPorIdParaActualizar(@Param("id") Integer id);

    @Query("select l from LiquidacionComision l left join fetch l.cheque where l.estado = :estado order by l.fechaGeneracion asc, l.id asc")
    List<LiquidacionComision> buscarPorEstado(@Param("estado") EstadoLiquidacion estado);

    @Query("select count(l) from LiquidacionComision l where l.distribuidor.id = :idDistribuidor and (l.periodoInicio = :inicio"
            + " or (l.estado <> co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion.ANULADA"
            + " and l.periodoInicio <= :fin and l.periodoFin >= :inicio))")
    long contarSolapadas(@Param("idDistribuidor") Integer idDistribuidor, @Param("inicio") Fecha inicio,
                         @Param("fin") Fecha fin);

    @Query("select l from LiquidacionComision l left join fetch l.cheque where l.distribuidor.id = :idDistribuidor order by l.periodoInicio desc, l.id desc")
    List<LiquidacionComision> buscarPorDistribuidor(@Param("idDistribuidor") Integer idDistribuidor);

    @Query("select l from LiquidacionComision l join fetch l.cheque c where c.consecutivo = :consecutivo")
    Optional<LiquidacionComision> buscarPorConsecutivoCheque(@Param("consecutivo") String consecutivo);

    @Query("select max(l.numero) from LiquidacionComision l where l.numero like concat(:prefijo, '%')")
    Optional<String> buscarUltimoNumero(@Param("prefijo") String prefijo);

    @Query("select max(c.consecutivo) from Cheque c where c.consecutivo like concat(:prefijo, '%')")
    Optional<String> buscarUltimoConsecutivoCheque(@Param("prefijo") String prefijo);
}