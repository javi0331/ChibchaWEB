package co.edu.udistrital.chibchaweb.mod07.servicio;

import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.CriterioBusquedaTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.SeguimientoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import java.util.List;
import java.util.Optional;

public interface ServicioTicket {

    Ticket registrar(Ticket ticket);

    List<CategoriaProblema> listarCategorias();

    Optional<Ticket> buscarPorId(Integer idTicket);

    List<Ticket> consultar(CriterioBusquedaTicket criterio);

    void registrarSeguimiento(Integer idTicket, SeguimientoTicket seguimiento);

    void registrarSeguimiento(Integer idTicket, SeguimientoTicket seguimiento, Integer idAgenteSolicitante);

    void cerrar(Integer idTicket, String solucion);

    void cerrar(Integer idTicket, String solucion, Integer idAgenteSolicitante);
}
