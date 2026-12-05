package co.edu.udistrital.chibchaweb.mod06.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.RepositorioLiquidacionComision;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MapeadorLiquidacionComision implements RepositorioLiquidacionComision {

    private static final String PREFIJO_NUMERO = "LQ-";
    private static final int DIGITOS_NUMERO = 4;
    private static final String PREFIJO_CHEQUE = "CH-";
    private static final int DIGITOS_CHEQUE = 6;
    private static final ZoneId ZONA_COLOMBIA = ZoneId.of("America/Bogota");

    private final LiquidacionComisionJpa liquidacionJpa;

    public MapeadorLiquidacionComision(LiquidacionComisionJpa liquidacionJpa) {
        this.liquidacionJpa = liquidacionJpa;
    }

    @Override
    public LiquidacionComision guardar(LiquidacionComision liquidacion) {
        return liquidacionJpa.save(liquidacion);
    }

    @Override
    public LiquidacionComision actualizar(LiquidacionComision liquidacion) {
        return liquidacionJpa.save(liquidacion);
    }

    @Override
    public Optional<LiquidacionComision> buscarPorId(Integer id) {
        return liquidacionJpa.buscarPorId(id);
    }

    @Override
    public Optional<LiquidacionComision> buscarPorIdParaActualizar(Integer id) {
        return liquidacionJpa.buscarPorIdParaActualizar(id);
    }

    @Override
    public List<LiquidacionComision> buscarPorEstado(EstadoLiquidacion estado) {
        return liquidacionJpa.buscarPorEstado(estado);
    }

    @Override
    public Boolean existeParaPeriodo(Integer idDistribuidor, Periodo periodo) {
        return liquidacionJpa.contarSolapadas(idDistribuidor, periodo.getInicio(), periodo.getFin()) > 0;
    }

    @Override
    public List<LiquidacionComision> buscarPorDistribuidor(Integer idDistribuidor) {
        return liquidacionJpa.buscarPorDistribuidor(idDistribuidor);
    }

    @Override
    public Optional<LiquidacionComision> buscarPorConsecutivoCheque(String consecutivo) {
        return liquidacionJpa.buscarPorConsecutivoCheque(consecutivo);
    }

    @Override
    public String siguienteNumero() {
        String prefijo = PREFIJO_NUMERO + LocalDate.now(ZONA_COLOMBIA).getYear() + "-";
        return prefijo + formatear(liquidacionJpa.buscarUltimoNumero(prefijo), prefijo, DIGITOS_NUMERO);
    }

    @Override
    public String siguienteConsecutivoCheque() {
        return PREFIJO_CHEQUE + formatear(liquidacionJpa.buscarUltimoConsecutivoCheque(PREFIJO_CHEQUE), PREFIJO_CHEQUE, DIGITOS_CHEQUE);
    }

    private String formatear(Optional<String> ultimo, String prefijo, int digitos) {
        int siguiente = ultimo.map(texto -> Integer.parseInt(texto.substring(prefijo.length())) + 1).orElse(1);
        return String.format("%0" + digitos + "d", siguiente);
    }
}