package co.edu.udistrital.chibchaweb.mod07.persistencia;

import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioNivelSoporte;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorNivelSoporte implements RepositorioNivelSoporte {

    private final NivelSoporteJpa nivelJpa;

    @PersistenceContext
    private EntityManager entityManager;

    public MapeadorNivelSoporte(NivelSoporteJpa nivelJpa) {
        this.nivelJpa = nivelJpa;
    }

    @Override
    public NivelSoporte guardar(NivelSoporte nivel) {
        return nivelJpa.save(nivel);
    }

    @Override
    public NivelSoporte actualizar(NivelSoporte nivel) {
        return nivelJpa.save(nivel);
    }

    @Override
    public Optional<NivelSoporte> buscarPorId(Integer id) {
        return nivelJpa.buscarPorId(id);
    }

    @Override
    public List<NivelSoporte> listarTodos() {
        return nivelJpa.listarTodos();
    }

    @Override
    public List<NivelSoporte> listarTodosParaActualizar() {
        List<NivelSoporte> niveles = nivelJpa.listarTodos();
        for (NivelSoporte nivel : niveles) {
            entityManager.refresh(nivel, LockModeType.PESSIMISTIC_WRITE);
        }
        return niveles;
    }
}
