package co.edu.udistrital.chibchaweb.mod07.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod07.dominio.EstadoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface TicketJpa extends Repository<Ticket, Integer> {

    Ticket save(Ticket ticket);

    @Query("select distinct t from Ticket t left join fetch t.seguimientos where t.id = :id")
    Optional<Ticket> buscarPorId(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :id")
    Optional<Ticket> buscarPorIdParaActualizar(@Param("id") Integer id);

    @Query("""
            select t from Ticket t
            join fetch t.reportadoPor
            join fetch t.sitioAfectado
            join fetch t.categoria
            left join fetch t.nivelActual n
            left join fetch t.agenteAsignado a
            where (:consecutivo is null or t.consecutivo = :consecutivo)
              and (:idContratante is null or t.reportadoPor.id = :idContratante)
              and (:idAgente is null or a.id = :idAgente)
              and (:estado is null or t.estado = :estado)
              and (:codigoNivel is null or n.codigo = :codigoNivel)
              and t.fechaApertura >= :desde and t.fechaApertura <= :hasta
            order by t.consecutivo desc
            """)
    List<Ticket> buscarFiltrados(@Param("consecutivo") String consecutivo,
                                 @Param("idContratante") Integer idContratante,
                                 @Param("idAgente") Integer idAgente,
                                 @Param("estado") EstadoTicket estado,
                                 @Param("codigoNivel") String codigoNivel,
                                 @Param("desde") FechaHora desde,
                                 @Param("hasta") FechaHora hasta,
                                 Pageable pagina);

    @Query("select count(t) from Ticket t where t.reportadoPor.id = :idContratante and t.estado <> :cerrado")
    long contarNoCerradosPorContratante(@Param("idContratante") Integer idContratante,
                                        @Param("cerrado") EstadoTicket cerrado);

    @Query("select count(t) from Ticket t where t.agenteAsignado.id = :idAgente and t.estado <> :cerrado")
    long contarNoCerradosPorAgente(@Param("idAgente") Integer idAgente, @Param("cerrado") EstadoTicket cerrado);

    @Query("select max(t.consecutivo) from Ticket t where t.consecutivo like concat(:prefijo, '%')")
    Optional<String> buscarUltimoConsecutivo(@Param("prefijo") String prefijo);
}
