package co.edu.udistrital.chibchaweb.mod06.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;

public interface ServicioComision {

    LiquidacionComision contabilizarBase(Integer idDistribuidor, Periodo periodo);
}
