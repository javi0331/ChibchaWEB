package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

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

    private List<Dominio> dominios = new ArrayList<>();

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

    public void agregarDominio(Dominio dominio) {
        exigirModificable();
        if (dominio == null) {
            throw new IllegalArgumentException("El dominio es obligatorio.");
        }
        dominios.add(dominio);
    }

    public void retirarDominio(Integer idDominio) {
        Dominio dominio = dominios.stream()
                .filter(d -> d.getId() != null && d.getId().equals(idDominio))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("El dominio no existe en el sitio."));
        dominios.remove(dominio);
    }

    public void darDeBaja() {
        if (estado == EstadoSitioWeb.DADO_DE_BAJA) {
            throw new IllegalStateException("El sitio ya está dado de baja.");
        }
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

    public List<Dominio> getDominios() {
        return Collections.unmodifiableList(dominios);
    }
}
