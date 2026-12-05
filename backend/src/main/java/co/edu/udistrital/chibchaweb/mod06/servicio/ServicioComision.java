package co.edu.udistrital.chibchaweb.mod06.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod06.dominio.Cheque;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import java.util.List;

public interface ServicioComision {

    Integer calcularComisiones(Periodo periodo);

    LiquidacionComision contabilizarBase(Integer idDistribuidor, Periodo periodo);

    List<LiquidacionComision> consultarLiquidaciones(Integer idDistribuidor, EstadoLiquidacion estado);

    List<LiquidacionComision> listarCalculadas();

    LiquidacionComision aprobarLiquidacion(Integer idLiquidacion, Integer idEmpleado);

    List<LiquidacionComision> listarAprobadasSinCheque();

    Cheque generarCheque(Integer idLiquidacion);
}
