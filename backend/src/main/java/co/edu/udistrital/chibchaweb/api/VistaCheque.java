package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod06.dominio.Cheque;
import java.math.BigDecimal;

public record VistaCheque(
        String consecutivo,
        String beneficiario,
        BigDecimal valor,
        String moneda,
        String valorEnLetras,
        String fecha,
        String estado,
        Integer idLiquidacion,
        String numeroLiquidacion) {

    public static VistaCheque de(Cheque cheque) {
        return new VistaCheque(
                cheque.getConsecutivo(),
                cheque.getBeneficiario(),
                cheque.getValor().getMonto(),
                cheque.getValor().getCodigoMoneda(),
                cheque.getValorEnLetras(),
                cheque.getFechaGiro().toString(),
                cheque.getEstado().name(),
                cheque.getLiquidacion().getId(),
                cheque.getLiquidacion().getNumero());
    }
}
