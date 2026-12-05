package co.edu.udistrital.chibchaweb.mod07.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioNivelSoporte {

    NivelSoporte guardar(NivelSoporte nivel);

    NivelSoporte actualizar(NivelSoporte nivel);

    Optional<NivelSoporte> buscarPorId(Integer id);

    List<NivelSoporte> listarTodos();

    List<NivelSoporte> listarTodosParaActualizar();
}
