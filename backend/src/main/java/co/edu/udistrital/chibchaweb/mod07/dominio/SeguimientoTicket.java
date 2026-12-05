package co.edu.udistrital.chibchaweb.mod07.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;

public class SeguimientoTicket {

    public static final int DESCRIPCION_MAXIMA = 2000;
    public static final int REGISTRADO_POR_MAXIMO = 254;

    private Integer id;

    private FechaHora fechaHora;

    private TipoSeguimiento tipo;

    private String descripcion;

    private String registradoPor;

    private Ticket ticket;

    protected SeguimientoTicket() {
    }

    public SeguimientoTicket(TipoSeguimiento tipo, String descripcion, String registradoPor, FechaHora fechaHora) {
        if (tipo == null) {
            throw new IllegalArgumentException("El seguimiento requiere su tipo.");
        }
        if (descripcion == null || descripcion.isBlank() || descripcion.strip().length() > DESCRIPCION_MAXIMA) {
            throw new IllegalArgumentException("La descripción del seguimiento debe tener entre 1 y "
                    + DESCRIPCION_MAXIMA + " caracteres.");
        }
        if (registradoPor == null || registradoPor.isBlank() || registradoPor.strip().length() > REGISTRADO_POR_MAXIMO) {
            throw new IllegalArgumentException("El seguimiento requiere quién lo registró.");
        }
        if (fechaHora == null) {
            throw new IllegalArgumentException("El seguimiento requiere su fecha y hora.");
        }
        this.tipo = tipo;
        this.descripcion = descripcion.strip();
        this.registradoPor = registradoPor.strip();
        this.fechaHora = fechaHora;
    }

    void setTicket(Ticket ticket) {
        this.ticket = ticket;
    }

    public Integer getId() {
        return id;
    }

    public FechaHora getFechaHora() {
        return fechaHora;
    }

    public TipoSeguimiento getTipo() {
        return tipo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getRegistradoPor() {
        return registradoPor;
    }

    public Ticket getTicket() {
        return ticket;
    }
}
