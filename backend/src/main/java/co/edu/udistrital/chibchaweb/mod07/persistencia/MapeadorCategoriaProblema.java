package co.edu.udistrital.chibchaweb.mod07.persistencia;

import co.edu.udistrital.chibchaweb.mod07.dominio.CategoriaProblema;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioCategoriaProblema;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorCategoriaProblema implements RepositorioCategoriaProblema {

    private final CategoriaProblemaJpa categoriaJpa;

    public MapeadorCategoriaProblema(CategoriaProblemaJpa categoriaJpa) {
        this.categoriaJpa = categoriaJpa;
    }

    @Override
    public CategoriaProblema guardar(CategoriaProblema categoria) {
        return categoriaJpa.save(categoria);
    }

    @Override
    public CategoriaProblema actualizar(CategoriaProblema categoria) {
        return categoriaJpa.save(categoria);
    }

    @Override
    public Optional<CategoriaProblema> buscarPorId(Integer id) {
        return categoriaJpa.buscarPorId(id);
    }

    @Override
    public List<CategoriaProblema> listarActivas() {
        return categoriaJpa.listarActivas();
    }
}
