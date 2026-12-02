package co.edu.udistrital.chibchaweb.mod05.dominio;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class Registrador {

    private Integer id;

    private String nombre;

    private String urlRecepcion;

    private String referenciaCredencial;

    private Set<String> extensionesSoportadas = new LinkedHashSet<>();

    private Boolean activo;

    protected Registrador() {
    }

    public Registrador(String nombre, String urlRecepcion, String referenciaCredencial, String extension) {
        this.nombre = nombre;
        this.urlRecepcion = urlRecepcion;
        this.referenciaCredencial = referenciaCredencial;
        this.activo = true;
        agregarExtension(extension);
    }

    public void modificar(String nombre, String urlRecepcion, String referenciaCredencial) {
        this.nombre = nombre;
        this.urlRecepcion = urlRecepcion;
        this.referenciaCredencial = referenciaCredencial;
    }

    public void agregarExtension(String extension) {
        extensionesSoportadas.add(normalizar(extension));
    }

    public void retirarExtension(String extension) {
        if (extensionesSoportadas.size() == 1 && soportaExtension(extension)) {
            throw new IllegalStateException("El registrador debe manejar al menos una extension.");
        }
        extensionesSoportadas.remove(normalizar(extension));
    }

    public Boolean soportaExtension(String extension) {
        return extension != null && extensionesSoportadas.contains(normalizar(extension));
    }

    public void desactivar() {
        this.activo = false;
    }

    private static String normalizar(String extension) {
        String limpia = extension.trim().toLowerCase();
        return limpia.startsWith(".") ? limpia : "." + limpia;
    }

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getUrlRecepcion() {
        return urlRecepcion;
    }

    public String getReferenciaCredencial() {
        return referenciaCredencial;
    }

    public Set<String> getExtensionesSoportadas() {
        return Collections.unmodifiableSet(extensionesSoportadas);
    }

    public Boolean getActivo() {
        return activo;
    }
}
