package co.edu.udistrital.chibchaweb.mod09.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class Rol {

    private Integer id;

    private String nombre;

    private String descripcion;

    private Rol rolPadre;

    private List<Rol> rolesHijos = new ArrayList<>();

    private Set<Permiso> permisos = new LinkedHashSet<>();

    protected Rol() {
    }

    public Rol(String nombre, String descripcion, Rol rolPadre) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.rolPadre = rolPadre;
    }

    public void agregarPermiso(Permiso permiso) {
        if (permiso == null) {
            throw new IllegalArgumentException("El permiso es obligatorio.");
        }
        boolean repetido = permisos.stream().anyMatch(p -> p.getCodigo().equals(permiso.getCodigo()));
        if (!repetido) {
            permisos.add(permiso);
        }
    }

    public void retirarPermiso(Integer idPermiso) {
        permisos.removeIf(p -> p.getId() != null && p.getId().equals(idPermiso));
    }

    public Boolean tienePermiso(String codigoPermiso) {
        if (codigoPermiso == null) {
            return false;
        }
        Set<Rol> visitados = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Rol actual = this; actual != null && visitados.add(actual); actual = actual.rolPadre) {
            if (actual.permisos.stream().anyMatch(p -> p.getCodigo().equals(codigoPermiso))) {
                return true;
            }
        }
        return false;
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

    public Set<Permiso> getPermisos() {
        return Collections.unmodifiableSet(permisos);
    }
}
