package co.edu.udistrital.chibchaweb.mod09.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Rol {

    private Integer id;

    private String nombre;

    private String descripcion;

    private Rol rolPadre;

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
