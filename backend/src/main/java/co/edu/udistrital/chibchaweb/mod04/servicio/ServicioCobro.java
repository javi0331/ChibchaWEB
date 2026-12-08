package co.edu.udistrital.chibchaweb.mod04.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import co.edu.udistrital.chibchaweb.mod04.integracion.RespuestaPasarela;
import java.util.List;
import java.util.Optional;

public interface ServicioCobro {

    Integer generarOrdenesDelCiclo(Fecha fecha);

    Integer cobrarPendientes(Fecha fecha);

    Optional<Pago> cobrarOrden(Integer idOrden);

    Optional<OrdenCobro> buscarOrdenPorId(Integer idOrden);

    List<OrdenCobro> consultarOrdenes(Integer idPagador, Periodo periodo);

    List<Pago> consultarPagos(EstadoPago estado, Periodo periodo);

    List<Pago> consultarHistorico(Integer idContratante, Periodo periodo);

    Dinero calcularTotalFacturado(Integer idContratante, Periodo periodo);

    void registrarResultado(String referenciaTransaccion, RespuestaPasarela respuesta);

    Pago actualizarPagoEnVerificacion(String referenciaTransaccion);
}
