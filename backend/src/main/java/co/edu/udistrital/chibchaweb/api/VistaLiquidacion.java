package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import java.math.BigDecimal;

public record VistaLiquidacion(
        Integer id,
        String numero,
        Integer idDistribuidor,
        String distribuidor,
        String periodoInicio,
        String periodoFin,
        Integer numeroDominios,
        BigDecimal baseComision,
        String categoriaAplicada,
        BigDecimal tasaAplicada,
        BigDecimal valorComision,
        String moneda,
        String estado,
        String fechaGeneracion) {

    public static VistaLiquidacion de(LiquidacionComision liquidacion) {
        return new VistaLiquidacion(
                liquidacion.getId(),
                liquidacion.getNumero(),
                liquidacion.getDistribuidor().getId(),
                liquidacion.getDistribuidor().getRazonSocial(),
                liquidacion.getPeriodo().getInicio().toString(),
                liquidacion.getPeriodo().getFin().toString(),
                liquidacion.getNumeroDominios(),
                liquidacion.getBaseComision().getMonto(),
                liquidacion.getCategoriaAplicada() == null ? null : liquidacion.getCategoriaAplicada().name(),
                liquidacion.getTasaAplicada(),
                liquidacion.getValorComision() == null ? null : liquidacion.getValorComision().getMonto(),
                liquidacion.getBaseComision().getCodigoMoneda(),
                liquidacion.getEstado().name(),
                liquidacion.getFechaGeneracion().toString());
    }
}
