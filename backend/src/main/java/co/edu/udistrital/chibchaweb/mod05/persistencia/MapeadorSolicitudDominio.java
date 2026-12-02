package co.edu.udistrital.chibchaweb.mod05.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod05.dominio.CriterioBusquedaSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.RepositorioSolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Repository
public class MapeadorSolicitudDominio implements RepositorioSolicitudDominio {

    private static final String PREFIJO_NUMERO = "SD-";
    private static final int DIGITOS_NUMERO = 6;
    private static final ZoneId ZONA_COLOMBIA = ZoneId.of("America/Bogota");
    private static final FechaHora INICIO_SIN_LIMITE = new FechaHora(new Fecha(1970, 1, 1), 0, 0, 0);
    private static final FechaHora FIN_SIN_LIMITE = new FechaHora(new Fecha(9999, 12, 31), 0, 0, 0);
    private static final List<EstadoSolicitud> ESTADOS_EN_CURSO =
            List.of(EstadoSolicitud.REGISTRADA, EstadoSolicitud.ENVIADA, EstadoSolicitud.EN_TRAMITE);

    private final SolicitudDominioJpa solicitudJpa;

    public MapeadorSolicitudDominio(SolicitudDominioJpa solicitudJpa) {
        this.solicitudJpa = solicitudJpa;
    }

    @Override
    public SolicitudDominio guardar(SolicitudDominio solicitud) {
        return solicitudJpa.save(solicitud);
    }

    @Override
    public SolicitudDominio actualizar(SolicitudDominio solicitud) {
        return solicitudJpa.save(solicitud);
    }

    @Override
    public Optional<SolicitudDominio> buscarPorId(Integer id) {
        return solicitudJpa.buscarPorId(id);
    }

    @Override
    public Optional<SolicitudDominio> buscarPorIdParaActualizar(Integer id) {
        return solicitudJpa.buscarPorIdParaActualizar(id);
    }

    @Override
    public Optional<SolicitudDominio> buscarPorNumero(String numero) {
        return solicitudJpa.buscarPorNumero(numero);
    }

    @Override
    public Boolean existeEnCurso(String nombreDominio) {
        String nombre = nombreDominio.trim().toLowerCase();
        return solicitudJpa.contarDominiosRegistrados(nombre) > 0
                || solicitudJpa.contarPorDominioYEstados(nombre, ESTADOS_EN_CURSO) > 0;
    }

    @Override
    public List<SolicitudDominio> buscarPorCriterio(CriterioBusquedaSolicitud criterio) {
        boolean todosLosClientes = criterio.getIdsCliente().isEmpty();
        List<Integer> idsCliente = todosLosClientes ? List.of(-1) : criterio.getIdsCliente();
        FechaHora desde = INICIO_SIN_LIMITE;
        FechaHora hasta = FIN_SIN_LIMITE;
        if (criterio.getPeriodo() != null) {
            desde = new FechaHora(criterio.getPeriodo().getInicio(), 0, 0, 0);
            hasta = new FechaHora(criterio.getPeriodo().getFin(), 23, 59, 59);
        }
        Pageable pagina = PageRequest.of(criterio.getPagina() - 1, criterio.getTamanioPagina());
        return solicitudJpa.buscarFiltradas(todosLosClientes, idsCliente, criterio.getIdRegistrador(),
                criterio.getEstado(), desde, hasta, pagina);
    }

    @Override
    public String siguienteNumero() {
        String prefijo = PREFIJO_NUMERO + LocalDate.now(ZONA_COLOMBIA).getYear() + "-";
        int siguiente = solicitudJpa.buscarUltimoNumero(prefijo)
                .map(numero -> Integer.parseInt(numero.substring(prefijo.length())) + 1)
                .orElse(1);
        return prefijo + String.format("%0" + DIGITOS_NUMERO + "d", siguiente);
    }
}
