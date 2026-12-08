package co.edu.udistrital.chibchaweb.mod04.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorOrdenCobro implements RepositorioOrdenCobro {

    private static final String PREFIJO_NUMERO = "OC-";
    private static final int DIGITOS_NUMERO = 6;
    private static final ZoneId ZONA_COLOMBIA = ZoneId.of("America/Bogota");

    private final OrdenCobroJpa ordenJpa;

    public MapeadorOrdenCobro(OrdenCobroJpa ordenJpa) {
        this.ordenJpa = ordenJpa;
    }

    @Override
    public OrdenCobro guardar(OrdenCobro orden) {
        return ordenJpa.save(orden);
    }

    @Override
    public OrdenCobro actualizar(OrdenCobro orden) {
        return ordenJpa.save(orden);
    }

    @Override
    public Optional<OrdenCobro> buscarPorId(Integer id) {
        return ordenJpa.buscarPorId(id);
    }

    @Override
    public Optional<OrdenCobro> buscarPorIdParaActualizar(Integer id) {
        return ordenJpa.buscarPorIdParaActualizar(id);
    }

    @Override
    public List<OrdenCobro> buscarPendientes() {
        return ordenJpa.buscarPendientes();
    }

    @Override
    public List<OrdenCobro> buscarTodas() {
        return ordenJpa.buscarTodas();
    }

    @Override
    public Optional<OrdenCobro> buscarPorReferenciaPago(String referencia) {
        return ordenJpa.buscarPorReferenciaPago(referencia);
    }

    @Override
    public List<OrdenCobro> buscarPendientesPorPagador(Integer idContratante) {
        return ordenJpa.buscarPendientesPorPagador(idContratante);
    }

    @Override
    public List<OrdenCobro> buscarPorPagador(Integer idContratante, Periodo periodo) {
        return ordenJpa.buscarPorPagador(idContratante, periodo.getInicio(), periodo.getFin());
    }

    @Override
    public String siguienteNumero() {
        String prefijo = PREFIJO_NUMERO + LocalDate.now(ZONA_COLOMBIA).getYear() + "-";
        int siguiente = ordenJpa.buscarUltimoNumero(prefijo)
                .map(numero -> Integer.parseInt(numero.substring(prefijo.length())) + 1)
                .orElse(1);
        return prefijo + String.format("%0" + DIGITOS_NUMERO + "d", siguiente);
    }
}
