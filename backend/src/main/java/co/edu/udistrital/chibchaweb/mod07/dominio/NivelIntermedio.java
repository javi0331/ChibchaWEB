package co.edu.udistrital.chibchaweb.mod07.dominio;

public class NivelIntermedio extends NivelSoporte {

    public NivelIntermedio() {
        super("N2", "Intermedio");
    }

    @Override
    protected Boolean puedeAtender(Ticket ticket) {
        return ticket.getPrioridad() != Prioridad.CRITICA;
    }
}
