package co.edu.udistrital.chibchaweb.mod04.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;

public class Pago {

    private Integer id;

    private FechaHora fechaHora;

    private Dinero monto;

    private String referenciaTransaccion;

    private String descripcionMedioPago;

    private EstadoPago estado;

    private String codigoAutorizacion;

    private String codigoRespuesta;

    private String numeroComprobante;

    private OrdenCobro orden;

    protected Pago() {
    }

    public Pago(Dinero monto, String descripcionMedioPago, String referenciaTransaccion, FechaHora fechaHora) {
        if (monto == null || monto.getMonto().signum() <= 0) {
            throw new IllegalArgumentException("El monto del pago debe ser mayor que cero.");
        }
        if (descripcionMedioPago == null || descripcionMedioPago.isBlank() || descripcionMedioPago.length() > 40) {
            throw new IllegalArgumentException("La descripción del medio de pago debe tener entre 1 y 40 caracteres.");
        }
        if (referenciaTransaccion == null || referenciaTransaccion.isBlank() || referenciaTransaccion.length() > 64) {
            throw new IllegalArgumentException("La referencia de transacción debe tener entre 1 y 64 caracteres.");
        }
        if (fechaHora == null) {
            throw new IllegalArgumentException("El pago requiere la fecha y hora del intento.");
        }
        this.monto = monto;
        this.descripcionMedioPago = descripcionMedioPago;
        this.referenciaTransaccion = referenciaTransaccion;
        this.fechaHora = fechaHora;
        this.estado = EstadoPago.EN_VERIFICACION;
    }

    public void registrarResultado(EstadoPago estado, String codigoAutorizacion, String codigoRespuesta) {
        if (this.estado != EstadoPago.EN_VERIFICACION) {
            throw new IllegalStateException("El pago ya tiene un resultado definitivo.");
        }
        if (estado == null || estado == EstadoPago.EN_VERIFICACION) {
            throw new IllegalArgumentException("El resultado debe ser APROBADO o RECHAZADO.");
        }
        if (estado == EstadoPago.APROBADO && (codigoAutorizacion == null || codigoAutorizacion.isBlank())) {
            throw new IllegalArgumentException("Un pago aprobado requiere el código de autorización.");
        }
        this.estado = estado;
        this.codigoAutorizacion = estado == EstadoPago.APROBADO ? codigoAutorizacion : null;
        this.codigoRespuesta = codigoRespuesta;
    }

    public void asignarComprobante(String numeroComprobante) {
        if (!estaAprobado()) {
            throw new IllegalStateException("Solo un pago aprobado tiene comprobante.");
        }
        if (numeroComprobante == null || numeroComprobante.isBlank() || numeroComprobante.length() > 30) {
            throw new IllegalArgumentException("El número de comprobante debe tener entre 1 y 30 caracteres.");
        }
        this.numeroComprobante = numeroComprobante;
    }

    public Boolean estaAprobado() {
        return estado == EstadoPago.APROBADO;
    }

    void asignarOrden(OrdenCobro orden) {
        this.orden = orden;
    }

    public Integer getId() {
        return id;
    }

    public FechaHora getFechaHora() {
        return fechaHora;
    }

    public Dinero getMonto() {
        return monto;
    }

    public String getReferenciaTransaccion() {
        return referenciaTransaccion;
    }

    public String getDescripcionMedioPago() {
        return descripcionMedioPago;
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

    public String getNumeroComprobante() {
        return numeroComprobante;
    }

    public OrdenCobro getOrden() {
        return orden;
    }
}
