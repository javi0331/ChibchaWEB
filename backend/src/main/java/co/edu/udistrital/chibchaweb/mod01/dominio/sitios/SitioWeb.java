package co.edu.udistrital.chibchaweb.mod01.dominio.sitios;

import co.edu.udistrital.chibchaweb.mod01.dominio.catalogo.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.catalogo.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.clientes.Cliente;
import co.edu.udistrital.chibchaweb.trv01.Fecha;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "sitio_web")
public class SitioWeb {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 63)
    private String nombre;

    @Column(nullable = false)
    private Fecha fechaContratacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Plataforma plataforma;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSitioWeb estado;

    @Column(nullable = false)
    private Fecha fechaProximoCobro;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_titular", nullable = false)
    private Cliente titular;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_paquete", nullable = false)
    private PaqueteHosting paquete;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_plan", nullable = false)
    private PlanPago plan;

    protected SitioWeb() {
    }

    public SitioWeb(String nombre, Plataforma plataforma, PaqueteHosting paquete, PlanPago plan, Fecha fechaContratacion) {
        this.nombre = nombre.toLowerCase();
        this.plataforma = plataforma;
        this.paquete = paquete;
        this.plan = plan;
        this.fechaContratacion = fechaContratacion;
        this.fechaProximoCobro = fechaContratacion.sumarMeses(plan.getMesesPeriodo());
        this.estado = EstadoSitioWeb.ACTIVO;
    }

    public void cambiarPaquete(PaqueteHosting paquete) {
        this.paquete = paquete;
    }

    public void cambiarPlan(PlanPago plan) {
        this.plan = plan;
    }

    public void cambiarPlataforma(Plataforma plataforma) {
        this.plataforma = plataforma;
    }

    public void avanzarFechaProximoCobro() {
        this.fechaProximoCobro = fechaProximoCobro.sumarMeses(plan.getMesesPeriodo());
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
