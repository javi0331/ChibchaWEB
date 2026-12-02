package co.edu.udistrital.chibchaweb.mod05.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;

public class ContactoDominio {

    public static final int NOMBRE_MAXIMO = 80;
    public static final int ORGANIZACION_MAXIMO = 120;

    private static final String PATRON_E164 = "\\+[1-9]\\d{6,14}";
    private static final String PATRON_CORREO = "[^@\\s]+@[^@\\s]+";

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

    public ContactoDominio(TipoContacto tipo, String nombre, String correo, String telefono, Direccion direccion) {
        if (tipo == null) {
            throw new IllegalArgumentException("El contacto requiere un tipo.");
        }
        String nombreLimpio = nombre == null ? "" : nombre.strip();
        if (nombreLimpio.isEmpty() || nombreLimpio.length() > NOMBRE_MAXIMO) {
            throw new IllegalArgumentException("El nombre del contacto debe tener entre 1 y " + NOMBRE_MAXIMO
                    + " caracteres.");
        }
        if (correo == null || !correo.strip().matches(PATRON_CORREO)) {
            throw new IllegalArgumentException("El correo del contacto no tiene un formato válido.");
        }
        if (telefono == null || !telefono.matches(PATRON_E164)) {
            throw new IllegalArgumentException("El teléfono del contacto debe estar en formato E.164, por ejemplo +573001234567.");
        }
        if (direccion == null || !direccion.esValida()) {
            throw new IllegalArgumentException("La dirección del contacto no es válida.");
        }
        this.tipo = tipo;
        this.nombre = nombreLimpio;
        this.correo = correo.strip().toLowerCase();
        this.telefono = telefono;
        this.direccion = direccion;
    }

    public void asignarOrganizacion(String organizacion) {
        if (organizacion == null || organizacion.isBlank()) {
            this.organizacion = null;
            return;
        }
        String limpia = organizacion.strip();
        if (limpia.length() > ORGANIZACION_MAXIMO) {
            throw new IllegalArgumentException("La organización del contacto admite hasta " + ORGANIZACION_MAXIMO
                    + " caracteres.");
        }
        this.organizacion = limpia;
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
