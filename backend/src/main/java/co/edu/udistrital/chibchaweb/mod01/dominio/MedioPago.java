package co.edu.udistrital.chibchaweb.mod01.dominio;

public abstract class MedioPago {

    private Integer id;

    private Fecha fechaRegistro;

    private Contratante titular;

    protected MedioPago() {
        this.fechaRegistro = FechaHora.ahora().getFecha();
    }

    public abstract Boolean esValido();

    void asignarTitular(Contratante titular) {
        this.titular = titular;
    }

    public Integer getId() {
        return id;
    }

    public Fecha getFechaRegistro() {
        return fechaRegistro;
    }

    public Contratante getTitular() {
        return titular;
    }
}
