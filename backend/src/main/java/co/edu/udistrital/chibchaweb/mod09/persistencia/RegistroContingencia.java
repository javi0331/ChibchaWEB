package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;

public class RegistroContingencia {

    private final String idOperacion;
    private final FechaHora fechaHora;
    private final String entidad;
    private final TipoOperacion tipoOperacion;
    private final String contenido;
    private final String nombreAlgoritmo;
    private final String idClave;
    private EstadoRegistroContingencia estado;

    public RegistroContingencia(String idOperacion, FechaHora fechaHora, String entidad, TipoOperacion tipoOperacion,
                                String contenido, String nombreAlgoritmo, String idClave) {
        this(idOperacion, fechaHora, entidad, tipoOperacion, contenido, nombreAlgoritmo, idClave,
                EstadoRegistroContingencia.PENDIENTE);
    }

    RegistroContingencia(String idOperacion, FechaHora fechaHora, String entidad, TipoOperacion tipoOperacion,
                         String contenido, String nombreAlgoritmo, String idClave, EstadoRegistroContingencia estado) {
        this.idOperacion = idOperacion;
        this.fechaHora = fechaHora;
        this.entidad = entidad;
        this.tipoOperacion = tipoOperacion;
        this.contenido = contenido;
        this.nombreAlgoritmo = nombreAlgoritmo;
        this.idClave = idClave;
        this.estado = estado;
    }

    public void marcarSincronizado() {
        estado = EstadoRegistroContingencia.SINCRONIZADO;
    }

    public void marcarEnConflicto() {
        estado = EstadoRegistroContingencia.EN_CONFLICTO;
    }

    public Boolean estaPendiente() {
        return estado == EstadoRegistroContingencia.PENDIENTE;
    }

    public String getIdOperacion() {
        return idOperacion;
    }

    public FechaHora getFechaHora() {
        return fechaHora;
    }

    public String getEntidad() {
        return entidad;
    }

    public TipoOperacion getTipoOperacion() {
        return tipoOperacion;
    }

    public String getContenido() {
        return contenido;
    }

    public String getNombreAlgoritmo() {
        return nombreAlgoritmo;
    }

    public String getIdClave() {
        return idClave;
    }

    public EstadoRegistroContingencia getEstado() {
        return estado;
    }

    @Override
    public String toString() {
        return "RegistroContingencia[" + idOperacion + ", " + entidad + ", " + tipoOperacion + ", " + estado + "]";
    }
}
