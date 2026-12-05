package co.edu.udistrital.chibchaweb.mod07.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioCategoriaProblema {

    CategoriaProblema guardar(CategoriaProblema categoria);

    CategoriaProblema actualizar(CategoriaProblema categoria);

    Optional<CategoriaProblema> buscarPorId(Integer id);

    List<CategoriaProblema> listarActivas();
}
