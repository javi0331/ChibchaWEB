package co.edu.udistrital.chibchaweb.mod09.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioPermiso {

    Optional<Permiso> buscarPorId(Integer id);

    List<Permiso> listarTodos();
}
