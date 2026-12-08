package co.edu.udistrital.chibchaweb.api;

public record RespuestaReclasificacion(Boolean cambio, Integer totalDominiosActivos, Integer umbral,
                                       String categoriaAnterior, String categoriaNueva,
                                       String fechaVigenciaCategoria, VistaDistribuidor distribuidor) {
}
