package co.edu.udistrital.chibchaweb.mod05.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SolicitudDominioJpa extends Repository<SolicitudDominio, Integer> {

    SolicitudDominio save(SolicitudDominio solicitud);

    @Query("select s from SolicitudDominio s where s.id = :id")
    Optional<SolicitudDominio> buscarPorId(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SolicitudDominio s where s.id = :id")
    Optional<SolicitudDominio> buscarPorIdParaActualizar(@Param("id") Integer id);

    @Query("select s from SolicitudDominio s where s.numero = :numero")
    Optional<SolicitudDominio> buscarPorNumero(@Param("numero") String numero);

    @Query("select count(s) from SolicitudDominio s where s.nombreDominio = :nombre and s.estado in :estados")
    long contarPorDominioYEstados(@Param("nombre") String nombre, @Param("estados") Collection<EstadoSolicitud> estados);

    @Query("select count(d) from Dominio d where d.nombre = :nombre")
    long contarDominiosRegistrados(@Param("nombre") String nombre);

    @Query("""
            select s from SolicitudDominio s
            where (:todosLosClientes = true or s.solicitante.id in :idsCliente)
              and (:idRegistrador is null or s.registrador.id = :idRegistrador)
              and (:estado is null or s.estado = :estado)
              and s.fechaSolicitud >= :desde and s.fechaSolicitud <= :hasta
            order by s.numero desc
            """)
    List<SolicitudDominio> buscarFiltradas(@Param("todosLosClientes") boolean todosLosClientes,
                                           @Param("idsCliente") List<Integer> idsCliente,
                                           @Param("idRegistrador") Integer idRegistrador,
                                           @Param("estado") EstadoSolicitud estado,
                                           @Param("desde") FechaHora desde,
                                           @Param("hasta") FechaHora hasta,
                                           Pageable pagina);

    @Query("select max(s.numero) from SolicitudDominio s where s.numero like concat(:prefijo, '%')")
    Optional<String> buscarUltimoNumero(@Param("prefijo") String prefijo);
}
