package co.edu.udistrital.chibchaweb.mod07.dominio;

public class NivelEspecializado extends NivelSoporte {

    public NivelEspecializado() {
        super("N3", "Especializado");
    }

    @Override
    protected Boolean puedeAtender(Ticket ticket) {
        return true;
    }
}
