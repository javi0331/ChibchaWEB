package co.edu.udistrital.chibchaweb.mod09.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "rol")
public class Rol {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 40)
    private String nombre;

    @Column(nullable = false, length = 255)
    private String descripcion;

    @ManyToOne
    @JoinColumn(name = "id_rol_padre")
    private Rol rolPadre;

    @OneToMany(mappedBy = "rolPadre")
    private List<Rol> rolesHijos = new ArrayList<>();

    protected Rol() {
    }

    public Rol(String nombre, String descripcion, Rol rolPadre) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.rolPadre = rolPadre;
    }

    public Boolean tienePermiso(String codigo) {
        return nombre.equals(codigo) || (rolPadre != null && rolPadre.tienePermiso(codigo));
    }

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Rol getRolPadre() {
        return rolPadre;
    }

    public List<Rol> getRolesHijos() {
        return Collections.unmodifiableList(rolesHijos);
    }
}
