package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod09.dominio.Permiso;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioPermiso;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorPermiso implements RepositorioPermiso {

    private final PermisoJpa permisoJpa;

    public MapeadorPermiso(PermisoJpa permisoJpa) {
        this.permisoJpa = permisoJpa;
    }

    @Override
    public Optional<Permiso> buscarPorId(Integer id) {
        return permisoJpa.buscarPorId(id);
    }

    @Override
    public List<Permiso> listarTodos() {
        return permisoJpa.listarTodos();
    }
}
