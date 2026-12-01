package co.edu.udistrital.chibchaweb.mod05.repositorio;

import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

public interface RepositorioSolicitudDominio extends Repository<SolicitudDominio, Integer> {

    String PREFIJO_NUMERO = "SD-";
    int DIGITOS_NUMERO = 6;
    ZoneId ZONA_COLOMBIA = ZoneId.of("America/Bogota");
    FechaHora INICIO_SIN_LIMITE = new FechaHora(new Fecha(1970, 1, 1), 0, 0, 0);
    FechaHora FIN_SIN_LIMITE = new FechaHora(new Fecha(9999, 12, 31), 0, 0, 0);

    SolicitudDominio save(SolicitudDominio solicitud);

    default SolicitudDominio guardar(SolicitudDominio solicitud) {
        return save(solicitud);
    }

    default SolicitudDominio actualizar(SolicitudDominio solicitud) {
        return save(solicitud);
    }

    @Query("select s from SolicitudDominio s where s.id = :id")
    Optional<SolicitudDominio> buscarPorId(@Param("id") Integer id);

    @Query("select s from SolicitudDominio s where s.numero = :numero")
    Optional<SolicitudDominio> buscarPorNumero(@Param("numero") String numero);

    default List<SolicitudDominio> buscarPorCriterio(CriterioBusquedaSolicitud criterio) {
        boolean todosLosClientes = criterio.getIdsCliente().isEmpty();
        List<Integer> idsCliente = todosLosClientes ? List.of(-1) : criterio.getIdsCliente();
        FechaHora desde = INICIO_SIN_LIMITE;
        FechaHora hasta = FIN_SIN_LIMITE;
        if (criterio.getPeriodo() != null) {
            desde = new FechaHora(criterio.getPeriodo().getInicio(), 0, 0, 0);
            hasta = new FechaHora(criterio.getPeriodo().getFin(), 23, 59, 59);
        }
        Pageable pagina = PageRequest.of(criterio.getPagina() - 1, criterio.getTamanioPagina());
        return buscarFiltradas(todosLosClientes, idsCliente, criterio.getIdRegistrador(), criterio.getEstado(),
                desde, hasta, pagina);
    }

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

    default String siguienteNumero() {
        String prefijo = PREFIJO_NUMERO + LocalDate.now(ZONA_COLOMBIA).getYear() + "-";
        int siguiente = buscarUltimoNumero(prefijo)
                .map(numero -> Integer.parseInt(numero.substring(prefijo.length())) + 1)
                .orElse(1);
        return prefijo + String.format("%0" + DIGITOS_NUMERO + "d", siguiente);
    }

    @Query("select max(s.numero) from SolicitudDominio s where s.numero like concat(:prefijo, '%')")
    Optional<String> buscarUltimoNumero(@Param("prefijo") String prefijo);
}
