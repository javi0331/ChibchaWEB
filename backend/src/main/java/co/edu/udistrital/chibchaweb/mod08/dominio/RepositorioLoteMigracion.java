package co.edu.udistrital.chibchaweb.mod08.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioLoteMigracion {

    LoteMigracion guardar(LoteMigracion lote);

    LoteMigracion actualizar(LoteMigracion lote);

    Optional<LoteMigracion> buscarPorId(Integer id);

    Optional<LoteMigracion> buscarPorIdParaActualizar(Integer id);

    List<LoteMigracion> listarPorEstado(EstadoLote estado);

    List<ReglaValidacion> listarReglas();
}
