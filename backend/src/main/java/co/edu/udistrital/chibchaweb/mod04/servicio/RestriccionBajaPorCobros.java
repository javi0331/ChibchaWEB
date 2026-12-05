package co.edu.udistrital.chibchaweb.mod04.servicio;

import co.edu.udistrital.chibchaweb.mod01.servicio.RestriccionBajaCliente;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Component
public class RestriccionBajaPorCobros implements RestriccionBajaCliente {

    private final RepositorioOrdenCobro repositorioOrdenCobro;

    public RestriccionBajaPorCobros(RepositorioOrdenCobro repositorioOrdenCobro) {
        this.repositorioOrdenCobro = repositorioOrdenCobro;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> obtenerImpedimento(Integer idCliente) {
        if (idCliente == null) {
            throw new IllegalArgumentException("Indica el cliente.");
        }
        if (repositorioOrdenCobro.buscarPendientesPorPagador(idCliente).isEmpty()) {
            return Optional.empty();
        }
        return Optional.of("No puedes darte de baja mientras tengas órdenes de cobro pendientes o pagos en verificación.");
    }
}
