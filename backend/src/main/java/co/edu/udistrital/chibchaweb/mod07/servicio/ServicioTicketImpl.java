package co.edu.udistrital.chibchaweb.mod07.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.CriterioBusquedaTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioCategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.SeguimientoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import co.edu.udistrital.chibchaweb.mod07.dominio.TipoSeguimiento;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
public class ServicioTicketImpl implements ServicioTicket {

    private static final Set<TipoSeguimiento> TIPOS_MANUALES = Set.of(TipoSeguimiento.ACCION,
            TipoSeguimiento.COMUNICACION);

    private final RepositorioTicket repositorioTicket;
    private final RepositorioCategoriaProblema repositorioCategoria;
    private final ServicioEnrutamiento servicioEnrutamiento;

    public ServicioTicketImpl(RepositorioTicket repositorioTicket, RepositorioCategoriaProblema repositorioCategoria,
                              ServicioEnrutamiento servicioEnrutamiento) {
        this.repositorioTicket = repositorioTicket;
        this.repositorioCategoria = repositorioCategoria;
        this.servicioEnrutamiento = servicioEnrutamiento;
    }

    @Override
    @Transactional
    public Ticket registrar(Ticket ticket) {
        if (ticket == null) {
            throw new IllegalArgumentException("El ticket es obligatorio.");
        }
        if (!ticket.getReportadoPor().estaActivo()) {
            throw new IllegalStateException("El cliente que reporta no está activo.");
        }
        repositorioCategoria.buscarPorId(ticket.getCategoria().getId())
                .filter(CategoriaProblema::getActiva)
                .orElseThrow(() -> new IllegalArgumentException("La categoría elegida no existe o no está activa."));
        ticket.setConsecutivo(repositorioTicket.siguienteConsecutivo());
        Ticket guardado = repositorioTicket.guardar(ticket);
        servicioEnrutamiento.clasificar(guardado.getId());
        return servicioEnrutamiento.asignar(guardado.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaProblema> listarCategorias() {
        return repositorioCategoria.listarActivas();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Ticket> buscarPorId(Integer idTicket) {
        return repositorioTicket.buscarPorId(idTicket);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Ticket> consultar(CriterioBusquedaTicket criterio) {
        if (criterio == null) {
            throw new IllegalArgumentException("El criterio de búsqueda es obligatorio.");
        }
        return repositorioTicket.buscarPorCriterio(criterio);
    }

    @Override
    @Transactional
    public void registrarSeguimiento(Integer idTicket, SeguimientoTicket seguimiento) {
        registrarSeguimiento(idTicket, seguimiento, null);
    }

    @Override
    @Transactional
    public void registrarSeguimiento(Integer idTicket, SeguimientoTicket seguimiento, Integer idAgenteSolicitante) {
        if (seguimiento == null) {
            throw new IllegalArgumentException("El seguimiento es obligatorio.");
        }
        if (!TIPOS_MANUALES.contains(seguimiento.getTipo())) {
            throw new IllegalArgumentException("El seguimiento debe ser de tipo ACCION o COMUNICACION; el "
                    + "escalamiento y el cierre se registran con su propia operación.");
        }
        Ticket ticket = buscarParaActualizar(idTicket);
        exigirAgenteAsignado(ticket, idAgenteSolicitante);
        ticket.agregarSeguimiento(seguimiento);
        repositorioTicket.actualizar(ticket);
    }

    @Override
    @Transactional
    public void cerrar(Integer idTicket, String solucion) {
        cerrar(idTicket, solucion, null);
    }

    @Override
    @Transactional
    public void cerrar(Integer idTicket, String solucion, Integer idAgenteSolicitante) {
        Ticket ticket = buscarParaActualizar(idTicket);
        exigirAgenteAsignado(ticket, idAgenteSolicitante);
        ticket.cerrar(solucion, FechaHora.ahora());
        repositorioTicket.actualizar(ticket);
    }

    private Ticket buscarParaActualizar(Integer idTicket) {
        return repositorioTicket.buscarPorIdParaActualizar(idTicket)
                .orElseThrow(() -> new NoSuchElementException("No existe el ticket " + idTicket + "."));
    }

    private void exigirAgenteAsignado(Ticket ticket, Integer idAgenteSolicitante) {
        if (idAgenteSolicitante == null || !ticket.estaAbierto()) {
            return;
        }
        AgenteSoporte asignado = ticket.getAgenteAsignado();
        if (asignado == null || !Objects.equals(asignado.getId(), idAgenteSolicitante)) {
            throw new IllegalStateException("El ticket " + ticket.getConsecutivo() + " ya no está asignado a usted.");
        }
    }
}
