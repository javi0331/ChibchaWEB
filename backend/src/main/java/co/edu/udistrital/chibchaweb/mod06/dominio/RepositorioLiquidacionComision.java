package co.edu.udistrital.chibchaweb.mod06.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import java.util.List;
import java.util.Optional;

public interface RepositorioLiquidacionComision {

    LiquidacionComision guardar(LiquidacionComision liquidacion);

    LiquidacionComision actualizar(LiquidacionComision liquidacion);

    Optional<LiquidacionComision> buscarPorId(Integer id);

    Optional<LiquidacionComision> buscarPorIdParaActualizar(Integer id);

    List<LiquidacionComision> buscarPorEstado(EstadoLiquidacion estado);

    Boolean existeParaPeriodo(Integer idDistribuidor, Periodo periodo);

    List<LiquidacionComision> buscarPorDistribuidor(Integer idDistribuidor);

    Optional<LiquidacionComision> buscarPorConsecutivoCheque(String consecutivo);

    String siguienteNumero();

    String siguienteConsecutivoCheque();
}