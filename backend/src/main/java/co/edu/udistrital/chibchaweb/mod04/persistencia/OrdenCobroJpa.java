package co.edu.udistrital.chibchaweb.mod04.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface OrdenCobroJpa extends Repository<OrdenCobro, Integer> {

    OrdenCobro save(OrdenCobro orden);

    @Query("select distinct o from OrdenCobro o left join fetch o.pagos where o.id = :id")
    Optional<OrdenCobro> buscarPorId(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrdenCobro o where o.id = :id")
    Optional<OrdenCobro> buscarPorIdParaActualizar(@Param("id") Integer id);

    @Query("select distinct o from OrdenCobro o left join fetch o.pagos where o.estado = co.edu.udistrital.chibchaweb.mod04.dominio.EstadoOrdenCobro.PENDIENTE order by o.fechaGeneracion asc, o.id asc")
    List<OrdenCobro> buscarPendientes();

    @Query("select distinct o from OrdenCobro o left join fetch o.pagos order by o.fechaGeneracion desc, o.id desc")
    List<OrdenCobro> buscarTodas();

    @Query("select distinct o from OrdenCobro o left join fetch o.pagos where o.id = (select p2.orden.id from Pago p2 where p2.referenciaTransaccion = :referencia)")
    Optional<OrdenCobro> buscarPorReferenciaPago(@Param("referencia") String referencia);

    @Query("select distinct o from OrdenCobro o left join fetch o.pagos where o.pagador.id = :idContratante and o.estado = co.edu.udistrital.chibchaweb.mod04.dominio.EstadoOrdenCobro.PENDIENTE order by o.fechaGeneracion asc, o.id asc")
    List<OrdenCobro> buscarPendientesPorPagador(@Param("idContratante") Integer idContratante);

    @Query("select distinct o from OrdenCobro o left join fetch o.pagos where o.pagador.id = :idContratante and o.fechaGeneracion >= :desde and o.fechaGeneracion <= :hasta order by o.fechaGeneracion desc, o.id desc")
    List<OrdenCobro> buscarPorPagador(@Param("idContratante") Integer idContratante, @Param("desde") Fecha desde, @Param("hasta") Fecha hasta);

    @Query("select max(o.numero) from OrdenCobro o where o.numero like concat(:prefijo, '%')")
    Optional<String> buscarUltimoNumero(@Param("prefijo") String prefijo);
}
