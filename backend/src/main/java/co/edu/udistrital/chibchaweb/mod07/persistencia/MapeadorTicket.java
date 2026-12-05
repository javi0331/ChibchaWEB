package co.edu.udistrital.chibchaweb.mod07.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod07.dominio.CriterioBusquedaTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.EstadoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorTicket implements RepositorioTicket {

    private static final String PREFIJO_CONSECUTIVO = "TK-";
    private static final int DIGITOS_CONSECUTIVO = 6;
    private static final ZoneId ZONA_COLOMBIA = ZoneId.of("America/Bogota");
    private static final FechaHora INICIO_SIN_LIMITE = new FechaHora(new Fecha(1970, 1, 1), 0, 0, 0);
    private static final FechaHora FIN_SIN_LIMITE = new FechaHora(new Fecha(9999, 12, 31), 0, 0, 0);

    private final TicketJpa ticketJpa;

    public MapeadorTicket(TicketJpa ticketJpa) {
        this.ticketJpa = ticketJpa;
    }

    @Override
    public Ticket guardar(Ticket ticket) {
        return ticketJpa.save(ticket);
    }

    @Override
    public Ticket actualizar(Ticket ticket) {
        return ticketJpa.save(ticket);
    }

    @Override
    public Optional<Ticket> buscarPorId(Integer id) {
        return ticketJpa.buscarPorId(id);
    }

    @Override
    public Optional<Ticket> buscarPorIdParaActualizar(Integer id) {
        return ticketJpa.buscarPorIdParaActualizar(id);
    }

    @Override
    public List<Ticket> buscarPorCriterio(CriterioBusquedaTicket criterio) {
        FechaHora desde = INICIO_SIN_LIMITE;
        FechaHora hasta = FIN_SIN_LIMITE;
        if (criterio.getPeriodo() != null) {
            desde = new FechaHora(criterio.getPeriodo().getInicio(), 0, 0, 0);
            hasta = new FechaHora(criterio.getPeriodo().getFin(), 23, 59, 59);
        }
        Pageable pagina = PageRequest.of(criterio.getPagina() - 1, criterio.getTamanioPagina());
        return ticketJpa.buscarFiltrados(criterio.getConsecutivo(), criterio.getIdContratante(),
                criterio.getIdAgente(), criterio.getEstado(), criterio.getCodigoNivel(), desde, hasta, pagina);
    }

    @Override
    public Integer contarAbiertosPorContratante(Integer idContratante) {
        return (int) ticketJpa.contarNoCerradosPorContratante(idContratante, EstadoTicket.CERRADO);
    }

    @Override
    public Integer contarAbiertosPorAgente(Integer idAgente) {
        return (int) ticketJpa.contarNoCerradosPorAgente(idAgente, EstadoTicket.CERRADO);
    }

    @Override
    public String siguienteConsecutivo() {
        String prefijo = PREFIJO_CONSECUTIVO + LocalDate.now(ZONA_COLOMBIA).getYear() + "-";
        int siguiente = ticketJpa.buscarUltimoConsecutivo(prefijo)
                .map(consecutivo -> Integer.parseInt(consecutivo.substring(prefijo.length())) + 1)
                .orElse(1);
        return prefijo + String.format("%0" + DIGITOS_CONSECUTIVO + "d", siguiente);
    }
}
