package co.edu.udistrital.chibchaweb.mod01.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorSitioWeb implements RepositorioSitioWeb {

    private final SitioWebJpa sitioWebJpa;

    public MapeadorSitioWeb(SitioWebJpa sitioWebJpa) {
        this.sitioWebJpa = sitioWebJpa;
    }

    @Override
    public SitioWeb guardar(SitioWeb sitioWeb) {
        return sitioWebJpa.save(sitioWeb);
    }

    @Override
    public SitioWeb actualizar(SitioWeb sitioWeb) {
        return sitioWebJpa.save(sitioWeb);
    }

    @Override
    public Optional<SitioWeb> buscarPorId(Integer id) {
        return sitioWebJpa.buscarPorId(id);
    }

    @Override
    public List<SitioWeb> buscarPorCliente(Integer idCliente) {
        return sitioWebJpa.buscarPorCliente(idCliente);
    }

    @Override
    public List<SitioWeb> buscarPorCobrar(Fecha fecha) {
        return sitioWebJpa.buscarPorCobrar(fecha);
    }
}
