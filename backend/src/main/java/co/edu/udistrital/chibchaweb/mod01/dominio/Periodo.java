package co.edu.udistrital.chibchaweb.mod01.dominio;

public final class Periodo {

    private final Fecha inicio;
    private final Fecha fin;

    public Periodo(Fecha inicio, Fecha fin) {
        if (fin.esAnterior(inicio)) {
            throw new IllegalArgumentException("El fin del periodo no puede ser anterior a su inicio.");
        }
        this.inicio = inicio;
        this.fin = fin;
    }

    public Boolean contiene(Fecha fecha) {
        return !fecha.esAnterior(inicio) && !fin.esAnterior(fecha);
    }

    public Fecha getInicio() {
        return inicio;
    }

    public Fecha getFin() {
        return fin;
    }
}
