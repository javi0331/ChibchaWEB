package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod08.integracion.FuenteDatosLegados.LineaRechazada;
import java.util.List;

public record RespuestaCargaMigracion(
        VistaLoteMigracion lote,
        Integer totalRechazadas,
        List<VistaLineaRechazada> lineasRechazadas) {

    public record VistaLineaRechazada(Integer numeroLinea, String motivo) {
    }

    public static RespuestaCargaMigracion de(VistaLoteMigracion lote, List<LineaRechazada> rechazadas) {
        return new RespuestaCargaMigracion(lote, rechazadas.size(),
                rechazadas.stream().map(r -> new VistaLineaRechazada(r.numeroLinea(), r.motivo())).toList());
    }
}
