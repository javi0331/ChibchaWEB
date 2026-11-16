package co.edu.udistrital.chibchaweb.mod01.dominio.catalogo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "plan_pago")
public class PlanPago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 40)
    private String nombre;

    @Column(nullable = false)
    private Integer mesesPeriodo;

    @Column(nullable = false)
    private Boolean activo;

    protected PlanPago() {
    }

    public PlanPago(String nombre, Integer mesesPeriodo) {
        this.nombre = nombre;
        this.mesesPeriodo = mesesPeriodo;
        this.activo = true;
    }

    public void modificar(String nombre, Integer mesesPeriodo) {
        this.nombre = nombre;
        this.mesesPeriodo = mesesPeriodo;
    }

    public void desactivar() {
        this.activo = false;
    }

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Integer getMesesPeriodo() {
        return mesesPeriodo;
    }

    public Boolean getActivo() {
        return activo;
    }
}
