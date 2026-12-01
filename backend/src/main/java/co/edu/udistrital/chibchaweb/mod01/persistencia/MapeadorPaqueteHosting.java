package co.edu.udistrital.chibchaweb.mod01.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPaqueteHosting;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorPaqueteHosting implements RepositorioPaqueteHosting {

    private final PaqueteHostingJpa paqueteHostingJpa;

    public MapeadorPaqueteHosting(PaqueteHostingJpa paqueteHostingJpa) {
        this.paqueteHostingJpa = paqueteHostingJpa;
    }

    @Override
    public PaqueteHosting guardar(PaqueteHosting paquete) {
        return paqueteHostingJpa.save(paquete);
    }

    @Override
    public PaqueteHosting actualizar(PaqueteHosting paquete) {
        return paqueteHostingJpa.save(paquete);
    }

    @Override
    public Optional<PaqueteHosting> buscarPorId(Integer id) {
        return paqueteHostingJpa.buscarPorId(id);
    }

    @Override
    public List<PaqueteHosting> listarActivos() {
        return paqueteHostingJpa.listarActivos();
    }
}
