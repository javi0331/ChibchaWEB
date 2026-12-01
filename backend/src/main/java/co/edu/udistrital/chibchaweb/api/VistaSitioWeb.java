package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import java.math.BigDecimal;

public record VistaSitioWeb(Integer id, String nombre, String plataforma, String paquete, String plan, String estado,
                            String fechaContratacion, String fechaProximoCobro, ValorPeriodo valorPeriodo) {

    public record ValorPeriodo(BigDecimal monto, String moneda) {
    }

    public static VistaSitioWeb de(SitioWeb sitio) {
        var valor = sitio.calcularValorPeriodo();
        return new VistaSitioWeb(sitio.getId(), sitio.getNombre(), sitio.getPlataforma().name(),
                sitio.getPaquete().getNombre(), sitio.getPlan().getNombre(), sitio.getEstado().name(),
                sitio.getFechaContratacion().toString(), sitio.getFechaProximoCobro().toString(),
                new ValorPeriodo(valor.getMonto(), valor.getCodigoMoneda()));
    }
}
