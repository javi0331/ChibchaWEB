package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioCliente {

    Cliente guardar(Cliente cliente);

    Cliente actualizar(Cliente cliente);

    Optional<Cliente> buscarPorId(Integer id);

    Optional<Cliente> buscarPorIdParaActualizar(Integer id);

    Optional<Cliente> buscarPorDocumento(TipoDocumento tipoDocumento, String numeroDocumento);

    List<Cliente> buscarPorCriterio(CriterioBusquedaCliente criterio);
}
