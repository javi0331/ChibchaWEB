package co.edu.udistrital.chibchaweb.api;

import java.util.List;

public record RespuestaCobroPendientes(String fecha, Integer ordenesPagadas, List<VistaResultadoCobro> resultados) {
}
