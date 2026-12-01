package co.edu.udistrital.chibchaweb.mod05.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "contacto_dominio", uniqueConstraints = @UniqueConstraint(columnNames = {"id_solicitud", "tipo"}))
public class ContactoDominio {

    private static final String PATRON_E164 = "\\+[1-9]\\d{6,14}";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 14)
    private TipoContacto tipo;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(length = 120)
    private String organizacion;

    @Column(nullable = false, length = 254)
    private String correo;

    @Column(nullable = false, length = 16)
    private String telefono;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "lineaDireccion", column = @Column(name = "direccion_linea", nullable = false, length = 150)),
            @AttributeOverride(name = "ciudad", column = @Column(name = "direccion_ciudad", nullable = false, length = 80)),
            @AttributeOverride(name = "region", column = @Column(name = "direccion_region", nullable = false, length = 80)),
            @AttributeOverride(name = "codigoPostal", column = @Column(name = "direccion_codigo_postal", length = 10)),
            @AttributeOverride(name = "codigoPais", column = @Column(name = "direccion_codigo_pais", nullable = false, length = 2))
    })
    private Direccion direccion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_solicitud", nullable = false)
    private SolicitudDominio solicitud;

    protected ContactoDominio() {
    }

    public ContactoDominio(TipoContacto tipo, String nombre, String organizacion, String correo, String telefono,
                           Direccion direccion) {
        if (telefono == null || !telefono.matches(PATRON_E164)) {
            throw new IllegalArgumentException("El teléfono del contacto debe estar en formato E.164, por ejemplo +573001234567.");
        }
        this.tipo = tipo;
        this.nombre = nombre;
        this.organizacion = organizacion;
        this.correo = correo.toLowerCase();
        this.telefono = telefono;
        this.direccion = direccion;
    }

    public Integer getId() {
        return id;
    }

    public TipoContacto getTipo() {
        return tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getOrganizacion() {
        return organizacion;
    }

    public String getCorreo() {
        return correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public Direccion getDireccion() {
        return direccion;
    }

    public SolicitudDominio getSolicitud() {
        return solicitud;
    }

    public void setSolicitud(SolicitudDominio solicitud) {
        this.solicitud = solicitud;
    }
}
