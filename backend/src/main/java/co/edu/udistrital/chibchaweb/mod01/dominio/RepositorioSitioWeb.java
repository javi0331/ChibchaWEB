package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioSitioWeb {

    SitioWeb guardar(SitioWeb sitioWeb);

    SitioWeb actualizar(SitioWeb sitioWeb);

    Optional<SitioWeb> buscarPorId(Integer id);

    List<SitioWeb> buscarPorCliente(Integer idCliente);

    List<SitioWeb> buscarPorCobrar(Fecha fecha);
}
