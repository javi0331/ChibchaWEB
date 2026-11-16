package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.sitios.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.repositorio.RepositorioSitioWeb;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ServicioSitioWebImpl implements ServicioSitioWeb {

    private final RepositorioSitioWeb repositorioSitioWeb;

    public ServicioSitioWebImpl(RepositorioSitioWeb repositorioSitioWeb) {
        this.repositorioSitioWeb = repositorioSitioWeb;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SitioWeb> buscarPorCliente(Integer idCliente) {
        return repositorioSitioWeb.buscarPorCliente(idCliente);
    }
}
