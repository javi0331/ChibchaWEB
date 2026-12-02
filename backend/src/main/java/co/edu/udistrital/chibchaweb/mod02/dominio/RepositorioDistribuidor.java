package co.edu.udistrital.chibchaweb.mod02.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioDistribuidor {

    Distribuidor guardar(Distribuidor distribuidor);

    Distribuidor actualizar(Distribuidor distribuidor);

    Optional<Distribuidor> buscarPorId(Integer id);

    Optional<Distribuidor> buscarPorNit(String nit);

    Optional<Distribuidor> buscarPorCliente(Integer idCliente);

    List<Distribuidor> buscarPorCriterio(CriterioBusquedaDistribuidor criterio);

    List<Distribuidor> listarActivos();
}
