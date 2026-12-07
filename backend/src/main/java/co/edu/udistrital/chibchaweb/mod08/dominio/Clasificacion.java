package co.edu.udistrital.chibchaweb.mod08.dominio;

public enum Clasificacion {
    SIN_VALIDAR,
    CONFIABLE,
    DUDOSO,
    NO_CONFIABLE;

    public Boolean esPeorQue(Clasificacion otra) {
        return ordinal() > otra.ordinal();
    }
}
