package co.edu.udistrital.chibchaweb.mod05.integracion;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import java.util.Optional;

public final class RespuestaRegistrador {

    private final String numeroSolicitud;
    private final EstadoSolicitud estado;
    private final String codigoRespuesta;
    private final String mensaje;
    private final Fecha fechaVencimiento;

    public RespuestaRegistrador(String numeroSolicitud, EstadoSolicitud estado, String codigoRespuesta,
                                String mensaje, Fecha fechaVencimiento) {
        if (fechaVencimiento != null && estado != EstadoSolicitud.APROBADA) {
            throw new IllegalArgumentException("La fecha de vencimiento solo aplica a una solicitud aprobada.");
        }
        this.numeroSolicitud = numeroSolicitud;
        this.estado = estado;
        this.codigoRespuesta = codigoRespuesta;
        this.mensaje = mensaje;
        this.fechaVencimiento = fechaVencimiento;
    }

    public Boolean esAprobada() {
        return estado == EstadoSolicitud.APROBADA;
    }

    public String getNumeroSolicitud() {
        return numeroSolicitud;
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public String getCodigoRespuesta() {
        return codigoRespuesta;
    }

    public String getMensaje() {
        return mensaje;
    }

    public Optional<Fecha> getFechaVencimiento() {
        return Optional.ofNullable(fechaVencimiento);
    }
}
