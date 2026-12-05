package co.edu.udistrital.chibchaweb.mod07.dominio;

import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public abstract class NivelSoporte {

    private Integer id;

    private String codigo;

    private String nombre;

    private Integer indiceRotacion = 0;

    private NivelSoporte siguiente;

    private List<AgenteSoporte> agentes = new ArrayList<>();

    protected NivelSoporte() {
    }

    protected NivelSoporte(String codigo, String nombre) {
        if (codigo == null || codigo.isBlank() || nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nivel requiere su código y su nombre.");
        }
        this.codigo = codigo;
        this.nombre = nombre;
    }

    public void establecerSiguiente(NivelSoporte siguiente) {
        if (siguiente == this) {
            throw new IllegalArgumentException("Un nivel no puede ser su propio siguiente.");
        }
        this.siguiente = siguiente;
    }

    public void agregarAgente(AgenteSoporte agente) {
        if (agente == null) {
            throw new IllegalArgumentException("Elige el agente que se agrega al nivel.");
        }
        boolean repetido = agentes.stream().anyMatch(existente -> existente == agente
                || (agente.getId() != null && Objects.equals(existente.getId(), agente.getId())));
        if (repetido) {
            throw new IllegalArgumentException("El agente ya pertenece a este nivel.");
        }
        agentes.add(agente);
    }

    public void retirarAgente(Integer idAgente) {
        boolean retirado = agentes.removeIf(agente -> Objects.equals(agente.getId(), idAgente));
        if (!retirado) {
            throw new IllegalArgumentException("El agente no pertenece a este nivel.");
        }
        if (indiceRotacion >= agentes.size()) {
            indiceRotacion = 0;
        }
    }

    public final Optional<NivelSoporte> atender(Ticket ticket, RepositorioTicket repositorioTicket) {
        if (puedeAtender(ticket)) {
            Optional<AgenteSoporte> agente = seleccionarAgente(repositorioTicket);
            if (agente.isPresent()) {
                ticket.asignarAgente(agente.get());
                indiceRotacion = agentes.indexOf(agente.get());
                return Optional.of(this);
            }
        }
        if (siguiente == null) {
            return Optional.empty();
        }
        return siguiente.atender(ticket, repositorioTicket);
    }

    protected abstract Boolean puedeAtender(Ticket ticket);

    protected Optional<AgenteSoporte> seleccionarAgente(RepositorioTicket repositorioTicket) {
        List<AgenteSoporte> candidatos = new ArrayList<>();
        int menorCarga = Integer.MAX_VALUE;
        for (AgenteSoporte agente : agentes) {
            if (!agente.estaHabilitado()) {
                continue;
            }
            int carga = repositorioTicket.contarAbiertosPorAgente(agente.getId());
            if (carga < menorCarga) {
                menorCarga = carga;
                candidatos.clear();
            }
            if (carga == menorCarga) {
                candidatos.add(agente);
            }
        }
        if (candidatos.isEmpty()) {
            return Optional.empty();
        }
        for (AgenteSoporte candidato : candidatos) {
            if (agentes.indexOf(candidato) > indiceRotacion) {
                return Optional.of(candidato);
            }
        }
        return Optional.of(candidatos.get(0));
    }

    public Integer getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public Integer getIndiceRotacion() {
        return indiceRotacion;
    }

    public NivelSoporte getSiguiente() {
        return siguiente;
    }

    public List<AgenteSoporte> getAgentes() {
        return Collections.unmodifiableList(agentes);
    }
}
