package co.edu.udistrital.chibchaweb.mod04.integracion;

import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;

public class RespuestaPasarela {

    private final EstadoPago estado;

    private final String codigoAutorizacion;

    private final String codigoRespuesta;

    private final String mensaje;

    public RespuestaPasarela(EstadoPago estado, String codigoAutorizacion, String codigoRespuesta, String mensaje) {
        if (estado == null) {
            throw new IllegalArgumentException("La respuesta de la pasarela requiere un estado.");
        }
        if (codigoRespuesta == null || codigoRespuesta.isBlank()) {
            throw new IllegalArgumentException("La respuesta de la pasarela requiere un código de respuesta.");
        }
        this.estado = estado;
        this.codigoAutorizacion = estado == EstadoPago.APROBADO ? codigoAutorizacion : null;
        this.codigoRespuesta = codigoRespuesta;
        this.mensaje = mensaje;
    }

    public Boolean esAprobada() {
        return estado == EstadoPago.APROBADO;
    }

    public Boolean esDefinitiva() {
        return estado == EstadoPago.APROBADO || estado == EstadoPago.RECHAZADO;
    }

    public EstadoPago getEstado() {
        return estado;
    }

    public String getCodigoAutorizacion() {
        return codigoAutorizacion;
    }

    public String getCodigoRespuesta() {
        return codigoRespuesta;
    }

    public String getMensaje() {
        return mensaje;
    }
}
