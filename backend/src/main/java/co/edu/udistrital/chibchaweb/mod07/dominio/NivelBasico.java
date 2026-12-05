package co.edu.udistrital.chibchaweb.mod07.dominio;

public class NivelBasico extends NivelSoporte {

    public NivelBasico() {
        super("N1", "Básico");
    }

    @Override
    protected Boolean puedeAtender(Ticket ticket) {
        return ticket.getPrioridad() == Prioridad.BAJA || ticket.getPrioridad() == Prioridad.MEDIA;
    }
}
