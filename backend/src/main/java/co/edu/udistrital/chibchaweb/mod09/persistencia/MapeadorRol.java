package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioRol;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public class MapeadorRol implements RepositorioRol {

    private final RolJpa rolJpa;

    public MapeadorRol(RolJpa rolJpa) {
        this.rolJpa = rolJpa;
    }

    @Override
    public Rol guardar(Rol rol) {
        return rolJpa.save(rol);
    }

    @Override
    public Rol actualizar(Rol rol) {
        return rolJpa.save(rol);
    }

    @Override
    public Optional<Rol> buscarPorId(Integer id) {
        return rolJpa.buscarPorId(id);
    }

    @Override
    public Optional<Rol> buscarPorNombre(String nombre) {
        return rolJpa.buscarPorNombre(nombre);
    }
}
