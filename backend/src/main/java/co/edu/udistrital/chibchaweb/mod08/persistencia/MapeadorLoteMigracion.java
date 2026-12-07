package co.edu.udistrital.chibchaweb.mod08.persistencia;

import co.edu.udistrital.chibchaweb.mod08.dominio.EstadoLote;
import co.edu.udistrital.chibchaweb.mod08.dominio.LoteMigracion;
import co.edu.udistrital.chibchaweb.mod08.dominio.ReglaValidacion;
import co.edu.udistrital.chibchaweb.mod08.dominio.RepositorioLoteMigracion;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorLoteMigracion implements RepositorioLoteMigracion {

    private final LoteMigracionJpa loteJpa;
    private final ReglaValidacionJpa reglaJpa;

    public MapeadorLoteMigracion(LoteMigracionJpa loteJpa, ReglaValidacionJpa reglaJpa) {
        this.loteJpa = loteJpa;
        this.reglaJpa = reglaJpa;
    }

    @Override
    public LoteMigracion guardar(LoteMigracion lote) {
        return loteJpa.save(lote);
    }

    @Override
    public LoteMigracion actualizar(LoteMigracion lote) {
        return loteJpa.save(lote);
    }

    @Override
    public Optional<LoteMigracion> buscarPorId(Integer id) {
        return loteJpa.buscarPorId(id);
    }

    @Override
    public Optional<LoteMigracion> buscarPorIdParaActualizar(Integer id) {
        return loteJpa.buscarPorIdParaActualizar(id);
    }

    @Override
    public List<LoteMigracion> listarPorEstado(EstadoLote estado) {
        return loteJpa.listarPorEstado(estado);
    }

    @Override
    public List<ReglaValidacion> listarReglas() {
        return reglaJpa.listarTodas();
    }
}
