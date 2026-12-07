package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod08.dominio.LoteMigracion;

public record VistaLoteMigracion(
        Integer id,
        String nombreArchivo,
        String fechaCarga,
        String estado,
        Integer totalLeidos,
        Integer totalConfiables,
        Integer totalDudosos,
        Integer totalNoConfiables,
        Integer totalConsolidados,
        Integer ultimoRegistroProcesado,
        String fechaConsolidacion,
        Boolean cuadraControl) {

    public static VistaLoteMigracion de(LoteMigracion lote) {
        return new VistaLoteMigracion(
                lote.getId(),
                lote.getNombreArchivoOrigen(),
                texto(lote.getFechaCarga()),
                lote.getEstado().name(),
                lote.getTotalLeidos(),
                lote.getTotalConfiables(),
                lote.getTotalDudosos(),
                lote.getTotalNoConfiables(),
                lote.getTotalConsolidados(),
                lote.getUltimoRegistroProcesado(),
                texto(lote.getFechaConsolidacion()),
                lote.cuadraControl());
    }

    private static String texto(FechaHora fecha) {
        return fecha == null ? null : fecha.toString();
    }
}
