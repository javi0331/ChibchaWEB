package co.edu.udistrital.chibchaweb.mod01.dominio;

public class Tarifa {

    private Integer id;

    private Dinero valor;

    private Fecha fechaVigencia;

    private PlanPago plan;

    protected Tarifa() {
    }

    public Tarifa(Dinero valor, Fecha fechaVigencia) {
        actualizarValor(valor, fechaVigencia);
    }

    public void actualizarValor(Dinero valor, Fecha fechaVigencia) {
        if (valor == null || valor.getMonto().signum() <= 0) {
            throw new IllegalArgumentException("El valor de la tarifa debe ser mayor que cero.");
        }
        if (fechaVigencia == null) {
            throw new IllegalArgumentException("La tarifa necesita una fecha de vigencia.");
        }
        this.valor = valor;
        this.fechaVigencia = fechaVigencia;
    }

    void asignarPlan(PlanPago plan) {
        this.plan = plan;
    }

    public Integer getId() {
        return id;
    }

    public Dinero getValor() {
        return valor;
    }

    public Fecha getFechaVigencia() {
        return fechaVigencia;
    }

    public PlanPago getPlan() {
        return plan;
    }
}
