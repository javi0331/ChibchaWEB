package co.edu.udistrital.chibchaweb.mod05.dominio;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "registrador")
public class Registrador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 120)
    private String nombre;

    @Column(nullable = false, length = 255)
    private String urlRecepcion;

    @Column(nullable = false, length = 120)
    private String referenciaCredencial;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "registrador_extension", joinColumns = @JoinColumn(name = "id_registrador"))
    @Column(name = "extension", nullable = false, length = 30)
    private Set<String> extensionesSoportadas = new LinkedHashSet<>();

    @Column(nullable = false)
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
