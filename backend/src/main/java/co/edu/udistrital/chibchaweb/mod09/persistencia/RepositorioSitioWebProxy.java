package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.Plataforma;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioPlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class RepositorioSitioWebProxy extends RepositorioConContingencia implements RepositorioSitioWeb {

    private static final String ENTIDAD = "SitioWeb";
    private static final int MAXIMO_AVANCES_COBRO = 1200;

    private final RepositorioSitioWeb repositorioReal;
    private final RepositorioCliente repositorioCliente;
    private final RepositorioPaqueteHosting repositorioPaquete;
    private final RepositorioPlanPago repositorioPlan;

    public RepositorioSitioWebProxy(@Qualifier("mapeadorSitioWeb") RepositorioSitioWeb repositorioReal,
                                    GestorArchivoContingencia gestor,
                                    @Value("${chibchaweb.contingencia.timeout-segundos:5}") Integer tiempoMaximoEsperaSegundos,
                                    EntityManager entityManager,
                                    @Qualifier("mapeadorCliente") RepositorioCliente repositorioCliente,
                                    RepositorioPaqueteHosting repositorioPaquete,
                                    RepositorioPlanPago repositorioPlan) {
        super(gestor, tiempoMaximoEsperaSegundos, entityManager);
        this.repositorioReal = repositorioReal;
        this.repositorioCliente = repositorioCliente;
        this.repositorioPaquete = repositorioPaquete;
        this.repositorioPlan = repositorioPlan;
    }

    @Override
    public String obtenerEntidad() {
        return ENTIDAD;
    }

    @Override
    public SitioWeb guardar(SitioWeb sitioWeb) {
        return escribir(() -> repositorioReal.guardar(sitioWeb), TipoOperacion.CREAR, () -> instantanea(sitioWeb));
    }

    @Override
    public SitioWeb actualizar(SitioWeb sitioWeb) {
        return escribir(() -> repositorioReal.actualizar(sitioWeb), TipoOperacion.ACTUALIZAR,
                () -> instantanea(sitioWeb));
    }

    @Override
    public Optional<SitioWeb> buscarPorId(Integer id) {
        return leer(() -> repositorioReal.buscarPorId(id));
    }

    @Override
    public List<SitioWeb> buscarPorCliente(Integer idCliente) {
        return leer(() -> repositorioReal.buscarPorCliente(idCliente));
    }

    @Override
    public List<SitioWeb> buscarPorCobrar(Fecha fecha) {
        return leer(() -> repositorioReal.buscarPorCobrar(fecha));
    }

    @Override
    public Boolean reintegrar(RegistroContingencia registro) {
        JsonNode contenido = leerJson(registro.getContenido());
        if (registro.getTipoOperacion() == TipoOperacion.CREAR) {
            return reintegrarCreacion(contenido);
        }
        return reintegrarActualizacion(contenido);
    }

    private Boolean reintegrarCreacion(JsonNode contenido) {
        Integer idTitular = entero(contenido, "idTitular");
        Optional<Cliente> titular = repositorioCliente.buscarPorId(idTitular);
        if (titular.isEmpty()) {
            return false;
        }
        String nombre = texto(contenido, "nombre");
        boolean yaAplicado = repositorioReal.buscarPorCliente(idTitular).stream()
                .anyMatch(existente -> existente.getNombre().equalsIgnoreCase(nombre));
        if (yaAplicado) {
            return true;
        }
        Optional<PaqueteHosting> paquete = repositorioPaquete.buscarPorId(entero(contenido, "idPaquete"));
        Optional<PlanPago> plan = repositorioPlan.buscarPorId(entero(contenido, "idPlan"));
        if (paquete.isEmpty() || plan.isEmpty()) {
            return false;
        }
        SitioWeb sitio = new SitioWeb(nombre, Plataforma.valueOf(texto(contenido, "plataforma")), paquete.get(),
                plan.get(), fecha(contenido, "fechaContratacion"));
        titular.get().agregarSitioWeb(sitio);
        aplicarEstadoYCobro(sitio, contenido);
        repositorioReal.guardar(sitio);
        return true;
    }

    private Boolean reintegrarActualizacion(JsonNode contenido) {
        Optional<SitioWeb> encontrado = repositorioReal.buscarPorId(entero(contenido, "id"));
        if (encontrado.isEmpty()) {
            return false;
        }
        SitioWeb sitio = encontrado.get();
        Integer idPaquete = entero(contenido, "idPaquete");
        Integer idPlan = entero(contenido, "idPlan");
        if (!idPaquete.equals(sitio.getPaquete().getId())) {
            Optional<PaqueteHosting> paquete = repositorioPaquete.buscarPorId(idPaquete);
            if (paquete.isEmpty()) {
                return false;
            }
            sitio.cambiarPaquete(paquete.get());
        }
        if (!idPlan.equals(sitio.getPlan().getId())) {
            Optional<PlanPago> plan = repositorioPlan.buscarPorId(idPlan);
            if (plan.isEmpty()) {
                return false;
            }
            sitio.cambiarPlan(plan.get());
        }
        Plataforma plataforma = Plataforma.valueOf(texto(contenido, "plataforma"));
        if (plataforma != sitio.getPlataforma()) {
            sitio.cambiarPlataforma(plataforma);
        }
        aplicarEstadoYCobro(sitio, contenido);
        repositorioReal.actualizar(sitio);
        return true;
    }

    private static void aplicarEstadoYCobro(SitioWeb sitio, JsonNode contenido) {
        Fecha proximoCobro = fecha(contenido, "fechaProximoCobro");
        int avances = 0;
        while (proximoCobro != null && sitio.getFechaProximoCobro().esAnterior(proximoCobro) && avances++ < MAXIMO_AVANCES_COBRO) {
            sitio.avanzarFechaProximoCobro();
        }
        if (EstadoSitioWeb.DADO_DE_BAJA.name().equals(texto(contenido, "estado"))
                && sitio.getEstado() != EstadoSitioWeb.DADO_DE_BAJA) {
            sitio.darDeBaja();
        }
    }

    private static String instantanea(SitioWeb sitio) {
        ObjectNode nodo = objeto();
        nodo.put("id", sitio.getId());
        nodo.put("nombre", sitio.getNombre());
        nodo.put("plataforma", sitio.getPlataforma().name());
        nodo.put("estado", sitio.getEstado().name());
        poner(nodo, "fechaContratacion", sitio.getFechaContratacion());
        poner(nodo, "fechaProximoCobro", sitio.getFechaProximoCobro());
        nodo.put("idTitular", sitio.getTitular().getId());
        nodo.put("idPaquete", sitio.getPaquete().getId());
        nodo.put("idPlan", sitio.getPlan().getId());
        return nodo.toString();
    }
}
