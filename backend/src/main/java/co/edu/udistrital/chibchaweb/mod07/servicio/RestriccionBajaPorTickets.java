package co.edu.udistrital.chibchaweb.mod07.servicio;

import co.edu.udistrital.chibchaweb.mod01.servicio.RestriccionBajaCliente;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioTicket;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Component
public class RestriccionBajaPorTickets implements RestriccionBajaCliente {

    private final RepositorioTicket repositorioTicket;

    public RestriccionBajaPorTickets(RepositorioTicket repositorioTicket) {
        this.repositorioTicket = repositorioTicket;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> obtenerImpedimento(Integer idCliente) {
        if (idCliente == null) {
            throw new IllegalArgumentException("Indica el cliente.");
        }
        if (repositorioTicket.contarAbiertosPorContratante(idCliente) == 0) {
            return Optional.empty();
        }
        return Optional.of("No puedes darte de baja mientras tengas tickets de soporte sin cerrar.");
    }
}
