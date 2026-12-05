package co.edu.udistrital.chibchaweb.mod09.persistencia;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ServicioSincronizacionImpl implements ServicioSincronizacion {

    private static final Logger REGISTRO = LoggerFactory.getLogger(ServicioSincronizacionImpl.class);

    private final GestorArchivoContingencia gestor;
    private final Map<String, RepositorioConContingencia> repositorios = new HashMap<>();
    private final TransactionTemplate transaccion;
    private final Boolean programacionActiva;
    private final ReentrantLock cerrojo = new ReentrantLock();

    public ServicioSincronizacionImpl(GestorArchivoContingencia gestor, List<RepositorioConContingencia> repositorios,
                                      PlatformTransactionManager administradorTransacciones,
                                      @Value("${chibchaweb.contingencia.programacion-activa:true}") Boolean programacionActiva) {
        this.gestor = gestor;
        repositorios.forEach(repositorio -> this.repositorios.put(repositorio.obtenerEntidad(), repositorio));
        this.transaccion = new TransactionTemplate(administradorTransacciones);
        this.programacionActiva = programacionActiva;
    }

    @Override
    public Integer sincronizar() {
        if (!cerrojo.tryLock()) {
            return 0;
        }
        try {
            int sincronizados = 0;
            for (RegistroContingencia registro : pendientesEnOrden()) {
                Boolean aplicado = reintegrar(registro);
                if (aplicado == null) {
                    break;
                }
                if (aplicado) {
                    gestor.marcarSincronizado(registro.getIdOperacion());
                    sincronizados++;
                } else {
                    gestor.marcarEnConflicto(registro.getIdOperacion());
                    REGISTRO.warn("Registro {} de contingencia en conflicto ({}).", registro.getIdOperacion(),
                            registro.getEntidad());
                }
            }
            return sincronizados;
        } finally {
            cerrojo.unlock();
        }
    }

    @Override
    public Boolean hayPendientes() {
        return !gestor.leerPendientes().isEmpty();
    }

    @Scheduled(fixedDelayString = "${chibchaweb.contingencia.intervalo-sincronizacion-ms:60000}",
            initialDelayString = "${chibchaweb.contingencia.intervalo-sincronizacion-ms:60000}")
    public void ejecutarSincronizacionProgramada() {
        if (!programacionActiva || !hayPendientes()) {
            return;
        }
        Integer sincronizados = sincronizar();
        gestor.depurarSincronizados();
        REGISTRO.info("Sincronizacion de contingencia: {} operaciones reintegradas.", sincronizados);
    }

    private Boolean reintegrar(RegistroContingencia registro) {
        RepositorioConContingencia repositorio = repositorios.get(registro.getEntidad());
        if (repositorio == null) {
            return false;
        }
        try {
            return transaccion.execute(estado -> repositorio.reintegrar(registro));
        } catch (RuntimeException e) {
            if (RepositorioConContingencia.esCaida(e)) {
                REGISTRO.warn("La base de datos sigue sin responder; la sincronizacion se reintenta mas tarde.");
                return null;
            }
            REGISTRO.warn("No se pudo reintegrar el registro {} ({}).", registro.getIdOperacion(),
                    e.getClass().getSimpleName());
            return false;
        }
    }

    private List<RegistroContingencia> pendientesEnOrden() {
        List<RegistroContingencia> pendientes = new ArrayList<>(gestor.leerPendientes());
        pendientes.sort((a, b) -> a.getFechaHora().esAnterior(b.getFechaHora()) ? -1
                : b.getFechaHora().esAnterior(a.getFechaHora()) ? 1 : 0);
        return pendientes;
    }
}
