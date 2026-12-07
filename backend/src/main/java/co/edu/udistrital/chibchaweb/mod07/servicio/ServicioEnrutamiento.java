package co.edu.udistrital.chibchaweb.mod07.servicio;

import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import java.util.Optional;

public interface ServicioEnrutamiento {

    Ticket clasificar(Integer idTicket);

    Ticket asignar(Integer idTicket);

    void asignarNivelAgente(Integer idAgente, Integer idNivel);

    Optional<NivelSoporte> buscarNivelDeAgente(Integer idAgente);

    Ticket escalar(Integer idTicket, String motivo);

    Ticket escalar(Integer idTicket, String motivo, Integer idAgenteSolicitante);
}
