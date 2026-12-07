package co.edu.udistrital.chibchaweb.mod07.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioEmpleado;
import co.edu.udistrital.chibchaweb.mod07.dominio.ConstructorCadenaSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioNivelSoporte;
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

@Service
public class ServicioEnrutamientoImpl implements ServicioEnrutamiento {

    private final RepositorioTicket repositorioTicket;
    private final RepositorioNivelSoporte repositorioNivel;
    private final ServicioEmpleado servicioEmpleado;
    private final ConstructorCadenaSoporte constructorCadena;

    public ServicioEnrutamientoImpl(RepositorioTicket repositorioTicket, RepositorioNivelSoporte repositorioNivel,
                                    ServicioEmpleado servicioEmpleado, ConstructorCadenaSoporte constructorCadena) {
        this.repositorioTicket = repositorioTicket;
        this.repositorioNivel = repositorioNivel;
        this.servicioEmpleado = servicioEmpleado;
        this.constructorCadena = constructorCadena;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NivelSoporte> buscarNivelDeAgente(Integer idAgente) {
        if (idAgente == null) {
            throw new IllegalArgumentException("Indica el agente.");
        }
        return repositorioNivel.listarTodos().stream()
                .filter(nivel -> nivel.getAgentes().stream().anyMatch(agente -> idAgente.equals(agente.getId())))
                .findFirst();
    }

    @Override
    @Transactional
    public Ticket clasificar(Integer idTicket) {
        Ticket ticket = buscarTicket(idTicket);
        if (ticket.getNivelActual() != null) {
            throw new IllegalStateException("El ticket " + ticket.getConsecutivo() + " ya fue clasificado.");
        }
        List<NivelSoporte> niveles = repositorioNivel.listarTodos();
        NivelSoporte primerNivel = constructorCadena.armar(niveles);
        NivelSoporte nivelInicial = buscarEnCadena(primerNivel, ticket.getCategoria().getNivelInicial())
                .orElseThrow(() -> new IllegalStateException("El nivel inicial de la categoría "
                        + ticket.getCategoria().getNombre() + " no forma parte de la cadena de soporte."));
        ticket.clasificar(nivelInicial, ticket.getCategoria().getPrioridadSugerida());
        return repositorioTicket.actualizar(ticket);
    }

    @Override
    @Transactional
    public Ticket asignar(Integer idTicket) {
        List<NivelSoporte> niveles = repositorioNivel.listarTodosParaActualizar();
        Ticket ticket = buscarTicket(idTicket);
        if (!ticket.estaAbierto()) {
            throw new IllegalStateException("El ticket " + ticket.getConsecutivo() + " está cerrado.");
        }
        if (ticket.getAgenteAsignado() != null) {
            throw new IllegalStateException("El ticket " + ticket.getConsecutivo() + " ya tiene un agente asignado.");
        }
        if (ticket.getNivelActual() == null) {
            throw new IllegalStateException("El ticket " + ticket.getConsecutivo() + " aún no está clasificado.");
        }
        NivelSoporte nivelActual = nivelActualEnCadena(ticket, niveles);
        if (asignarEnCadena(ticket, nivelActual).isEmpty()) {
            return ticket;
        }
        return repositorioTicket.actualizar(ticket);
    }

    @Override
    @Transactional
    public void asignarNivelAgente(Integer idAgente, Integer idNivel) {
        if (idAgente == null || idNivel == null) {
            throw new IllegalArgumentException("Indica el agente y el nivel de soporte.");
        }
        List<NivelSoporte> niveles = repositorioNivel.listarTodosParaActualizar();
        AgenteSoporte agente = servicioEmpleado.buscarAgente(idAgente)
                .orElseThrow(() -> new NoSuchElementException("No existe el agente de soporte " + idAgente + "."));
        if (!agente.estaActivo()) {
            throw new IllegalStateException("El agente de soporte no está activo.");
        }
        NivelSoporte destino = niveles.stream().filter(nivel -> Objects.equals(nivel.getId(), idNivel)).findFirst()
                .orElseThrow(() -> new NoSuchElementException("No existe el nivel de soporte " + idNivel + "."));
        Optional<NivelSoporte> origen = niveles.stream()
                .filter(nivel -> nivel.getAgentes().stream().anyMatch(miembro -> Objects.equals(miembro.getId(), idAgente)))
                .findFirst();
        if (origen.isPresent() && mismoNivel(origen.get(), destino)) {
            throw new IllegalStateException("El agente ya pertenece al nivel " + destino.getCodigo() + ".");
        }
        origen.ifPresent(nivel -> nivel.retirarAgente(idAgente));
        destino.agregarAgente(agente);
        origen.ifPresent(repositorioNivel::actualizar);
        repositorioNivel.actualizar(destino);
    }

    @Override
    @Transactional
    public Ticket escalar(Integer idTicket, String motivo) {
        return escalar(idTicket, motivo, null);
    }

    @Override
    @Transactional
    public Ticket escalar(Integer idTicket, String motivo, Integer idAgenteSolicitante) {
        List<NivelSoporte> niveles = repositorioNivel.listarTodosParaActualizar();
        Ticket ticket = repositorioTicket.buscarPorIdParaActualizar(idTicket)
                .orElseThrow(() -> new NoSuchElementException("No existe el ticket " + idTicket + "."));
        if (!ticket.estaAbierto()) {
            throw new IllegalStateException("El ticket " + ticket.getConsecutivo() + " está cerrado.");
        }
        exigirAgenteAsignado(ticket, idAgenteSolicitante);
        if (ticket.getNivelActual() == null) {
            throw new IllegalStateException("El ticket " + ticket.getConsecutivo() + " aún no está clasificado.");
        }
        NivelSoporte nivelActual = nivelActualEnCadena(ticket, niveles);
        NivelSoporte siguiente = nivelActual.getSiguiente();
        if (siguiente == null) {
            throw new IllegalStateException("El ticket " + ticket.getConsecutivo()
                    + " ya está en el último nivel de soporte (" + nivelActual.getCodigo() + ").");
        }
        ticket.escalar(siguiente, motivo, FechaHora.ahora());
        asignarEnCadena(ticket, siguiente);
        return repositorioTicket.actualizar(ticket);
    }

    private Optional<NivelSoporte> asignarEnCadena(Ticket ticket, NivelSoporte nivelActual) {
        Optional<NivelSoporte> nivelQueLoTomo = nivelActual.atender(ticket, repositorioTicket);
        if (nivelQueLoTomo.isEmpty()) {
            return nivelQueLoTomo;
        }
        AgenteSoporte agente = ticket.getAgenteAsignado();
        servicioEmpleado.buscarAgente(agente.getId())
                .filter(AgenteSoporte::estaHabilitado)
                .orElseThrow(() -> new IllegalStateException("El agente elegido ya no está habilitado."));
        NivelSoporte nivel = nivelQueLoTomo.get();
        if (!mismoNivel(nivel, nivelActual)) {
            ticket.agregarSeguimiento(new SeguimientoTicket(TipoSeguimiento.ESCALAMIENTO,
                    "Derivado del nivel " + nivelActual.getCodigo() + " al " + nivel.getCodigo()
                            + " porque el primero no tenía un agente habilitado que pudiera atenderlo.",
                    Ticket.REGISTRADO_POR_SISTEMA, FechaHora.ahora()));
            ticket.clasificar(nivel, ticket.getPrioridad());
        }
        repositorioNivel.actualizar(nivel);
        return nivelQueLoTomo;
    }

    private NivelSoporte nivelActualEnCadena(Ticket ticket, List<NivelSoporte> niveles) {
        NivelSoporte primerNivel = constructorCadena.armar(niveles);
        return buscarEnCadena(primerNivel, ticket.getNivelActual())
                .orElseThrow(() -> new IllegalStateException("El nivel actual del ticket "
                        + ticket.getConsecutivo() + " no forma parte de la cadena de soporte."));
    }

    private void exigirAgenteAsignado(Ticket ticket, Integer idAgenteSolicitante) {
        if (idAgenteSolicitante == null) {
            return;
        }
        AgenteSoporte asignado = ticket.getAgenteAsignado();
        if (asignado == null || !Objects.equals(asignado.getId(), idAgenteSolicitante)) {
            throw new IllegalStateException("El ticket " + ticket.getConsecutivo() + " ya no está asignado a usted.");
        }
    }

    private Ticket buscarTicket(Integer idTicket) {
        return repositorioTicket.buscarPorId(idTicket)
                .orElseThrow(() -> new NoSuchElementException("No existe el ticket " + idTicket + "."));
    }

    private Optional<NivelSoporte> buscarEnCadena(NivelSoporte primerNivel, NivelSoporte buscado) {
        for (NivelSoporte nivel = primerNivel; nivel != null; nivel = nivel.getSiguiente()) {
            if (mismoNivel(nivel, buscado)) {
                return Optional.of(nivel);
            }
        }
        return Optional.empty();
    }

    private boolean mismoNivel(NivelSoporte a, NivelSoporte b) {
        return a == b || (a.getId() != null && Objects.equals(a.getId(), b.getId()));
    }
}
