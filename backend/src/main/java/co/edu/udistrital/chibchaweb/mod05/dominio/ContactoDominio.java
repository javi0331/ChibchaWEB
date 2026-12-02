package co.edu.udistrital.chibchaweb.mod05.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;

public class ContactoDominio {

    private static final String PATRON_E164 = "\\+[1-9]\\d{6,14}";

    private Integer id;

    private TipoContacto tipo;

    private String nombre;

    private String organizacion;

    private String correo;

    private String telefono;

    private Direccion direccion;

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
