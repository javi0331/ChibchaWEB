package co.edu.udistrital.chibchaweb.mod09.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "sesion")
public class Sesion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 128)
    private String identificador;

    @Column(nullable = false)
    private FechaHora inicio;

    @Column(nullable = false)
    private FechaHora vencimiento;

    private FechaHora cierre;

    protected Sesion() {
    }

    public Sesion(String identificador, FechaHora inicio, FechaHora vencimiento) {
        this.identificador = identificador;
        this.inicio = inicio;
        this.vencimiento = vencimiento;
    }

    public void cerrar(FechaHora fecha) {
        if (cierre == null) {
            this.cierre = fecha;
        }
    }

    public Boolean estaActiva(FechaHora ahora) {
        return cierre == null && ahora.esAnterior(vencimiento);
    }

    public Integer getId() {
        return id;
    }

    public String getIdentificador() {
        return identificador;
    }

    public FechaHora getInicio() {
        return inicio;
    }

    public FechaHora getVencimiento() {
        return vencimiento;
    }

    public FechaHora getCierre() {
        return cierre;
    }
}
