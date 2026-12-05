package co.edu.udistrital.chibchaweb.mod07.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Contratante;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Ticket {

    public static final int DESCRIPCION_MINIMA = 10;
    public static final int DESCRIPCION_MAXIMA = 2000;
    public static final int SOLUCION_MAXIMA = 2000;
    public static final int MOTIVO_MAXIMO = 2000;
    public static final String REGISTRADO_POR_SISTEMA = "sistema";

    private Integer id;

    private String consecutivo;

    private String descripcion;

    private Prioridad prioridad;

    private EstadoTicket estado;

    private FechaHora fechaApertura;

    private FechaHora fechaCierre;

    private String solucion;

    private Contratante reportadoPor;

    private SitioWeb sitioAfectado;

    private CategoriaProblema categoria;

    private NivelSoporte nivelActual;

    private AgenteSoporte agenteAsignado;

    private List<SeguimientoTicket> seguimientos = new ArrayList<>();

    protected Ticket() {
    }

    public Ticket(String consecutivo, String descripcion, Contratante reportadoPor, SitioWeb sitioAfectado,
                  CategoriaProblema categoria, FechaHora fechaApertura) {
        if (consecutivo == null || consecutivo.isBlank()) {
            throw new IllegalArgumentException("El ticket requiere su consecutivo.");
        }
        if (descripcion == null || descripcion.strip().length() < DESCRIPCION_MINIMA
                || descripcion.strip().length() > DESCRIPCION_MAXIMA) {
            throw new IllegalArgumentException("La descripción debe tener entre " + DESCRIPCION_MINIMA + " y "
                    + DESCRIPCION_MAXIMA + " caracteres.");
        }
        if (reportadoPor == null) {
            throw new IllegalArgumentException("El ticket requiere quién lo reporta.");
        }
        if (sitioAfectado == null) {
            throw new IllegalArgumentException("El ticket requiere el sitio afectado.");
        }
        if (categoria == null) {
            throw new IllegalArgumentException("Elige la categoría del problema.");
        }
        if (fechaApertura == null) {
            throw new IllegalArgumentException("El ticket requiere su fecha de apertura.");
        }
        this.consecutivo = consecutivo;
        this.descripcion = descripcion.strip();
        this.reportadoPor = reportadoPor;
        this.sitioAfectado = sitioAfectado;
        this.categoria = categoria;
        this.fechaApertura = fechaApertura;
        this.prioridad = categoria.getPrioridadSugerida();
        this.estado = EstadoTicket.ABIERTO;
    }

    public void clasificar(NivelSoporte nivel, Prioridad prioridad) {
        exigirAbierto("clasificar");
        if (nivel == null || prioridad == null) {
            throw new IllegalArgumentException("La clasificación requiere el nivel y la prioridad.");
        }
        this.nivelActual = nivel;
        this.prioridad = prioridad;
    }

    public void asignarAgente(AgenteSoporte agente) {
        exigirAbierto("asignar");
        if (agente == null) {
            throw new IllegalArgumentException("Elige el agente que atenderá el ticket.");
        }
        this.agenteAsignado = agente;
        this.estado = EstadoTicket.ASIGNADO;
    }

    public void escalar(NivelSoporte nivel, String motivo, FechaHora fecha) {
        exigirAbierto("escalar");
        if (nivel == null) {
            throw new IllegalArgumentException("Elige el nivel al que se escala el ticket.");
        }
        if (motivo == null || motivo.isBlank() || motivo.strip().length() > MOTIVO_MAXIMO) {
            throw new IllegalArgumentException("El motivo del escalamiento debe tener entre 1 y " + MOTIVO_MAXIMO
                    + " caracteres.");
        }
        SeguimientoTicket escalamiento = new SeguimientoTicket(TipoSeguimiento.ESCALAMIENTO, motivo,
                quienRegistra(), fecha);
        this.nivelActual = nivel;
        this.agenteAsignado = null;
        this.estado = EstadoTicket.ESCALADO;
        vincular(escalamiento);
    }

    public void agregarSeguimiento(SeguimientoTicket seguimiento) {
        exigirAbierto("registrar seguimientos en");
        if (seguimiento == null) {
            throw new IllegalArgumentException("El seguimiento es obligatorio.");
        }
        vincular(seguimiento);
    }

    public void cerrar(String solucion, FechaHora fecha) {
        exigirAbierto("cerrar");
        if (solucion == null || solucion.isBlank() || solucion.strip().length() > SOLUCION_MAXIMA) {
            throw new IllegalArgumentException("La solución debe tener entre 1 y " + SOLUCION_MAXIMA
                    + " caracteres.");
        }
        SeguimientoTicket cierre = new SeguimientoTicket(TipoSeguimiento.CIERRE, solucion, quienRegistra(), fecha);
        this.solucion = solucion.strip();
        this.fechaCierre = fecha;
        this.estado = EstadoTicket.CERRADO;
        vincular(cierre);
    }

    public Boolean estaAbierto() {
        return estado != EstadoTicket.CERRADO;
    }

    private void exigirAbierto(String accion) {
        if (!estaAbierto()) {
            throw new IllegalStateException("No se puede " + accion + " un ticket cerrado.");
        }
    }

    private void vincular(SeguimientoTicket seguimiento) {
        seguimiento.setTicket(this);
        seguimientos.add(seguimiento);
    }

    private String quienRegistra() {
        return agenteAsignado == null ? REGISTRADO_POR_SISTEMA : agenteAsignado.getCorreo();
    }

    public Integer getId() {
        return id;
    }

    public String getConsecutivo() {
        return consecutivo;
    }

    public void setConsecutivo(String consecutivo) {
        this.consecutivo = consecutivo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public EstadoTicket getEstado() {
        return estado;
    }

    public FechaHora getFechaApertura() {
        return fechaApertura;
    }

    public FechaHora getFechaCierre() {
        return fechaCierre;
    }

    public String getSolucion() {
        return solucion;
    }

    public Contratante getReportadoPor() {
        return reportadoPor;
    }

    public SitioWeb getSitioAfectado() {
        return sitioAfectado;
    }

    public CategoriaProblema getCategoria() {
        return categoria;
    }

    public NivelSoporte getNivelActual() {
        return nivelActual;
    }

    public AgenteSoporte getAgenteAsignado() {
        return agenteAsignado;
    }

    public List<SeguimientoTicket> getSeguimientos() {
        return Collections.unmodifiableList(seguimientos);
    }
}
