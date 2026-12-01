package co.edu.udistrital.chibchaweb.mod09.dominio;

import java.util.Optional;

public interface RepositorioRol {

    Rol guardar(Rol rol);

    Rol actualizar(Rol rol);

    Optional<Rol> buscarPorId(Integer id);

    Optional<Rol> buscarPorNombre(String nombre);
}
