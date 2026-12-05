package co.edu.udistrital.chibchaweb.mod06.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod04.servicio.ServicioCobro;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.RepositorioLiquidacionComision;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.NoSuchElementException;

@Service
public class ServicioComisionImpl implements ServicioComision {

    private final RepositorioLiquidacionComision repositorioLiquidacion;
    private final ServicioDistribuidor servicioDistribuidor;
    private final ServicioCobro servicioCobro;

    public ServicioComisionImpl(RepositorioLiquidacionComision repositorioLiquidacion,
                                ServicioDistribuidor servicioDistribuidor, ServicioCobro servicioCobro) {
        this.repositorioLiquidacion = repositorioLiquidacion;
        this.servicioDistribuidor = servicioDistribuidor;
        this.servicioCobro = servicioCobro;
    }

    @Override
    @Transactional
    public LiquidacionComision contabilizarBase(Integer idDistribuidor, Periodo periodo) {
        if (idDistribuidor == null) {
            throw new IllegalArgumentException("Indica el distribuidor.");
        }
        if (periodo == null) {
            throw new IllegalArgumentException("Indica el periodo a liquidar.");
        }
        Distribuidor distribuidor = servicioDistribuidor.buscarPorId(idDistribuidor)
                .orElseThrow(() -> new NoSuchElementException("El distribuidor no existe."));
        if (repositorioLiquidacion.existeParaPeriodo(idDistribuidor, periodo)) {
            throw new IllegalStateException("El distribuidor ya tiene una liquidación para ese periodo.");
        }
        Dinero base = servicioCobro.calcularTotalFacturado(idDistribuidor, periodo);
        LiquidacionComision liquidacion = new LiquidacionComision(repositorioLiquidacion.siguienteNumero(),
                distribuidor, periodo, distribuidor.getTotalDominiosActivos(), base, FechaHora.ahora().getFecha());
        return repositorioLiquidacion.guardar(liquidacion);
    }
}
