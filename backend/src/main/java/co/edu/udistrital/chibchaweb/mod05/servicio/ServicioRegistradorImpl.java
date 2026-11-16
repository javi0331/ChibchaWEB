package co.edu.udistrital.chibchaweb.mod05.servicio;

import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.repositorio.RepositorioRegistrador;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ServicioRegistradorImpl implements ServicioRegistrador {

    private final RepositorioRegistrador repositorioRegistrador;

    public ServicioRegistradorImpl(RepositorioRegistrador repositorioRegistrador) {
        this.repositorioRegistrador = repositorioRegistrador;
    }

    @Override
    @Transactional
    public Registrador crear(Registrador registrador) {
        return repositorioRegistrador.guardar(registrador);
    }

    @Override
    @Transactional
    public Registrador actualizar(Registrador registrador) {
        return repositorioRegistrador.actualizar(registrador);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Registrador> listarActivos() {
        return repositorioRegistrador.listarActivos();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Registrador> buscarPorExtension(String extension) {
        return repositorioRegistrador.listarActivos().stream()
                .filter(registrador -> registrador.soportaExtension(extension))
                .toList();
    }
}
