package co.edu.udistrital.chibchaweb.mod04.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import java.util.List;
import java.util.Optional;

public interface RepositorioOrdenCobro {

    OrdenCobro guardar(OrdenCobro orden);

    OrdenCobro actualizar(OrdenCobro orden);

    Optional<OrdenCobro> buscarPorId(Integer id);

    Optional<OrdenCobro> buscarPorIdParaActualizar(Integer id);

    List<OrdenCobro> buscarPendientes();

    List<OrdenCobro> buscarTodas();

    Optional<OrdenCobro> buscarPorReferenciaPago(String referencia);

    List<OrdenCobro> buscarPendientesPorPagador(Integer idContratante);

    List<OrdenCobro> buscarPorPagador(Integer idContratante, Periodo periodo);

    String siguienteNumero();
}
