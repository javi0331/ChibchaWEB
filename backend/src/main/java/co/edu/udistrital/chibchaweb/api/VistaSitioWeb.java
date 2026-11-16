package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.sitios.SitioWeb;

public record VistaSitioWeb(Integer id, String nombre, String plataforma, String paquete, String plan, String estado) {

    public static VistaSitioWeb de(SitioWeb sitio) {
        return new VistaSitioWeb(sitio.getId(), sitio.getNombre(), sitio.getPlataforma().name(),
                sitio.getPaquete().getNombre(), sitio.getPlan().getNombre(), sitio.getEstado().name());
    }
}
