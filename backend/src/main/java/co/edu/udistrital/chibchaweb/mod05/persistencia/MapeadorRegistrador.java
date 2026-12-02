package co.edu.udistrital.chibchaweb.mod05.persistencia;

import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.RepositorioRegistrador;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorRegistrador implements RepositorioRegistrador {

    private final RegistradorJpa registradorJpa;

    public MapeadorRegistrador(RegistradorJpa registradorJpa) {
        this.registradorJpa = registradorJpa;
    }

    @Override
    public Registrador guardar(Registrador registrador) {
        return registradorJpa.save(registrador);
    }

    @Override
    public Registrador actualizar(Registrador registrador) {
        return registradorJpa.save(registrador);
    }

    @Override
    public Optional<Registrador> buscarPorId(Integer id) {
        return registradorJpa.buscarPorId(id);
    }

    @Override
    public List<Registrador> listarActivos() {
        return registradorJpa.listarActivos();
    }
}
