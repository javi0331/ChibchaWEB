package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod04.dominio.LineaCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import java.math.BigDecimal;
import java.util.List;

public record VistaOrdenCobro(
        Integer id,
        String numero,
        String estado,
        String fechaGeneracion,
        String fechaLimitePago,
        Integer idPagador,
        String pagador,
        BigDecimal total,
        String moneda,
        List<VistaLinea> lineas) {

    public record VistaLinea(
            String concepto,
            Integer idSitioWeb,
            String sitioWeb,
            String periodoInicio,
            String periodoFin,
            BigDecimal valor) {

        static VistaLinea de(LineaCobro linea) {
            return new VistaLinea(linea.getConcepto(), linea.getSitioWeb().getId(), linea.getSitioWeb().getNombre(),
                    linea.getPeriodo().getInicio().toString(), linea.getPeriodo().getFin().toString(),
                    linea.getValor().getMonto());
        }
    }

    public static VistaOrdenCobro de(OrdenCobro orden) {
        return new VistaOrdenCobro(
                orden.getId(),
                orden.getNumero(),
                orden.getEstado().name(),
                orden.getFechaGeneracion().toString(),
                orden.getFechaLimitePago().toString(),
                orden.getPagador().getId(),
                orden.getPagador().obtenerNombreCompleto(),
                orden.calcularTotal().getMonto(),
                orden.calcularTotal().getCodigoMoneda(),
                orden.getLineas().stream().map(VistaLinea::de).toList());
    }
}
