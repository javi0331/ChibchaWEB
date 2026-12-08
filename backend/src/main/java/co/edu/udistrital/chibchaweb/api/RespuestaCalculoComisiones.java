package co.edu.udistrital.chibchaweb.api;

public record RespuestaCalculoComisiones(String desde, String hasta, Integer liquidacionesCalculadas,
                                         Integer distribuidoresActivos, Integer distribuidoresConPagos,
                                         String motivoSinCalculo) {
}
