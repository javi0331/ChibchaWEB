package co.edu.udistrital.chibchaweb.mod05.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioRegistrador {

    Registrador guardar(Registrador registrador);

    Registrador actualizar(Registrador registrador);

    Optional<Registrador> buscarPorId(Integer id);

    List<Registrador> listarActivos();
}
