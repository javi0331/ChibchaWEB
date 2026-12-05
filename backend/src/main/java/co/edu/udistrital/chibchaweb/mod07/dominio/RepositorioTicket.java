package co.edu.udistrital.chibchaweb.mod07.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioTicket {

    Ticket guardar(Ticket ticket);

    Ticket actualizar(Ticket ticket);

    Optional<Ticket> buscarPorId(Integer id);

    Optional<Ticket> buscarPorIdParaActualizar(Integer id);

    List<Ticket> buscarPorCriterio(CriterioBusquedaTicket criterio);

    Integer contarAbiertosPorContratante(Integer idContratante);

    Integer contarAbiertosPorAgente(Integer idAgente);

    String siguienteConsecutivo();
}
