package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;

public record VistaNivelSoporte(Integer id, String codigo, String nombre) {

    public static VistaNivelSoporte de(NivelSoporte nivel) {
        return new VistaNivelSoporte(nivel.getId(), nivel.getCodigo(), nivel.getNombre());
    }
}
