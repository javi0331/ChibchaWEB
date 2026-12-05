package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import java.math.BigDecimal;

public record VistaPago(
        String referencia,
        String estado,
        String codigoRespuesta,
        String numeroComprobante,
        String fechaHora,
        String medioPago,
        BigDecimal monto,
        String moneda) {

    public static VistaPago de(Pago pago) {
        return new VistaPago(
                pago.getReferenciaTransaccion(),
                pago.getEstado().name(),
                pago.getCodigoRespuesta(),
                pago.getNumeroComprobante(),
                pago.getFechaHora().toString(),
                pago.getDescripcionMedioPago(),
                pago.getMonto().getMonto(),
                pago.getMonto().getCodigoMoneda());
    }
}
