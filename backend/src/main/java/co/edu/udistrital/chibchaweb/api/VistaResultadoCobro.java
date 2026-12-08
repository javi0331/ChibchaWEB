package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import java.math.BigDecimal;

public record VistaResultadoCobro(
        Integer idOrden,
        String numeroOrden,
        Integer idPagador,
        String pagador,
        BigDecimal monto,
        String moneda,
        String estado,
        String referencia,
        String numeroComprobante,
        String motivo,
        String fechaHora) {

    public static final String SIN_INTENTO = "SIN_INTENTO";

    public static VistaResultadoCobro de(Pago pago) {
        OrdenCobro orden = pago.getOrden();
        return new VistaResultadoCobro(orden.getId(), orden.getNumero(), orden.getPagador().getId(),
                orden.getPagador().obtenerNombreCompleto(), pago.getMonto().getMonto(),
                pago.getMonto().getCodigoMoneda(), pago.getEstado().name(), pago.getReferenciaTransaccion(),
                pago.getNumeroComprobante(), motivoDe(pago), pago.getFechaHora().toString());
    }

    public static VistaResultadoCobro sinIntento(OrdenCobro orden) {
        return new VistaResultadoCobro(orden.getId(), orden.getNumero(), orden.getPagador().getId(),
                orden.getPagador().obtenerNombreCompleto(), orden.calcularTotal().getMonto(),
                orden.calcularTotal().getCodigoMoneda(), SIN_INTENTO, null, null,
                "No se cobró: el pagador no tiene una tarjeta vigente.", null);
    }

    private static String motivoDe(Pago pago) {
        String codigo = pago.getCodigoRespuesta();
        return switch (pago.getEstado()) {
            case APROBADO -> null;
            case EN_VERIFICACION -> "La pasarela aún no confirma el cargo; queda en verificación.";
            case RECHAZADO -> switch (codigo == null ? "" : codigo) {
                case "51" -> "Fondos insuficientes (código 51).";
                case "05" -> "El emisor no autorizó la transacción (código 05).";
                case "25" -> "La pasarela no encontró la transacción (código 25).";
                default -> "Rechazado por la pasarela (código " + codigo + ").";
            };
        };
    }
}
