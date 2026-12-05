package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;

public record VistaCategoriaProblema(Integer id, String nombre, String descripcion, String prioridadSugerida) {

    public static VistaCategoriaProblema de(CategoriaProblema categoria) {
        return new VistaCategoriaProblema(categoria.getId(), categoria.getNombre(), categoria.getDescripcion(),
                categoria.getPrioridadSugerida().name());
    }
}
