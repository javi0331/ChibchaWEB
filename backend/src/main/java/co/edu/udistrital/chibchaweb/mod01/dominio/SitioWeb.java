package co.edu.udistrital.chibchaweb.mod01.dominio;

public class SitioWeb {

    private Integer id;

    private String nombre;

    private Fecha fechaContratacion;

    private Plataforma plataforma;

    private EstadoSitioWeb estado;

    private Fecha fechaProximoCobro;

    private Cliente titular;

    private PaqueteHosting paquete;

    private PlanPago plan;

    protected SitioWeb() {
    }

    public SitioWeb(String nombre, Plataforma plataforma, PaqueteHosting paquete, PlanPago plan, Fecha fechaContratacion) {
        this.nombre = nombre.toLowerCase();
        this.plataforma = plataforma;
        this.paquete = paquete;
        this.plan = plan;
        this.fechaContratacion = fechaContratacion;
        this.fechaProximoCobro = fechaContratacion;
        this.estado = EstadoSitioWeb.ACTIVO;
    }

    public void cambiarPaquete(PaqueteHosting paquete) {
        exigirModificable();
        if (paquete == null || !paquete.getActivo()) {
            throw new IllegalArgumentException("El paquete elegido no está activo.");
        }
        this.paquete = paquete;
    }

    public void cambiarPlan(PlanPago plan) {
        exigirModificable();
        if (plan == null || !plan.getActivo()) {
            throw new IllegalArgumentException("El plan elegido no está activo.");
        }
        this.plan = plan;
    }

    public void cambiarPlataforma(Plataforma plataforma) {
        exigirModificable();
        if (plataforma == null) {
            throw new IllegalArgumentException("La plataforma es obligatoria.");
        }
        this.plataforma = plataforma;
    }

    private void exigirModificable() {
        if (estado == EstadoSitioWeb.DADO_DE_BAJA) {
            throw new IllegalStateException("Un sitio dado de baja no se puede modificar.");
        }
    }

    public void avanzarFechaProximoCobro() {
        this.fechaProximoCobro = fechaProximoCobro.sumarMeses(plan.getMesesPeriodo());
    }

    public Dinero calcularValorPeriodo() {
        return paquete.obtenerTarifa(plan)
                .orElseThrow(() -> new IllegalStateException("El paquete no tiene tarifa para ese plan."))
                .getValor();
    }

    public Boolean estaPorCobrar(Fecha fecha) {
        return estado == EstadoSitioWeb.ACTIVO && !fecha.esAnterior(fechaProximoCobro);
    }

    public void darDeBaja() {
        this.estado = EstadoSitioWeb.DADO_DE_BAJA;
    }

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Fecha getFechaContratacion() {
        return fechaContratacion;
    }

    public Plataforma getPlataforma() {
        return plataforma;
    }

    public EstadoSitioWeb getEstado() {
        return estado;
    }

    public Fecha getFechaProximoCobro() {
        return fechaProximoCobro;
    }

    public Cliente getTitular() {
        return titular;
    }

    public void setTitular(Cliente titular) {
        this.titular = titular;
    }

    public PaqueteHosting getPaquete() {
        return paquete;
    }

    public PlanPago getPlan() {
        return plan;
    }
}
