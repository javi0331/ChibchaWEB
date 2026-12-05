package co.edu.udistrital.chibchaweb.mod07.servicio;

import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioCategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class ServicioTicketImpl implements ServicioTicket {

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
}
