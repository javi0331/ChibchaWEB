package co.edu.udistrital.chibchaweb.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioEmpleado;
import co.edu.udistrital.chibchaweb.mod07.dominio.NivelSoporte;
import co.edu.udistrital.chibchaweb.mod07.dominio.RepositorioNivelSoporte;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

abstract class BaseApiTickets extends BaseApiSolicitudes {

    static final String RUTA_TICKETS = "/api/tickets";
    private static final AtomicInteger CONSECUTIVO_AGENTE = new AtomicInteger(8100000);
    private static final Map<Integer, String> CORREOS_AGENTES = new ConcurrentHashMap<>();

    @Autowired
    private RepositorioNivelSoporte repositorioNivel;

    @Autowired
    private RepositorioEmpleado repositorioEmpleado;

    @Autowired
    private TransactionTemplate transaccion;

    @BeforeEach
    void vaciarNiveles() {
        transaccion.executeWithoutResult(estado -> {
            for (NivelSoporte nivel : repositorioNivel.listarTodos()) {
                List.copyOf(nivel.getAgentes()).forEach(agente -> nivel.retirarAgente(agente.getId()));
                repositorioNivel.actualizar(nivel);
            }
        });
    }

    protected int agenteEnNivel(String codigoNivel) throws Exception {
        int idAgente = crearAgente();
        transaccion.executeWithoutResult(estado -> {
            AgenteSoporte agente = (AgenteSoporte) repositorioEmpleado.buscarPorId(idAgente).orElseThrow();
            NivelSoporte nivel = repositorioNivel.listarTodos().stream()
                    .filter(candidato -> candidato.getCodigo().equals(codigoNivel)).findFirst().orElseThrow();
            nivel.agregarAgente(agente);
            repositorioNivel.actualizar(nivel);
        });
        return idAgente;
    }

    protected int crearAgente() throws Exception {
        int numero = CONSECUTIVO_AGENTE.incrementAndGet();
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipoDocumento", "CC");
        cuerpo.put("numeroDocumento", String.valueOf(numero));
        cuerpo.put("nombres", "Agente");
        cuerpo.put("apellidos", "Numero" + numero);
        cuerpo.put("correo", "agente" + numero + "@chibchaweb.co");
        cuerpo.put("telefono", "+573001112233");
        cuerpo.put("area", "Soporte");
        cuerpo.put("especialidad", "DNS");
        cuerpo.put("fechaIngreso", "2026-03-01");
        cuerpo.put("contrasenia", CONTRASENIA);
        String respuesta = mvc.perform(post("/api/empleados/agentes-soporte").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + administrador())
                        .content(json.writeValueAsString(cuerpo)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int idAgente = json.readTree(respuesta).get("id").asInt();
        CORREOS_AGENTES.put(idAgente, "agente" + numero + "@chibchaweb.co");
        return idAgente;
    }

    protected String correoAgente(int idAgente) {
        return CORREOS_AGENTES.get(idAgente);
    }

    protected String tokenAgente(int idAgente) throws Exception {
        return entrar(correoAgente(idAgente), CONTRASENIA);
    }

    protected int idNivel(String codigoNivel) {
        return transaccion.execute(estado -> repositorioNivel.listarTodos().stream()
                .filter(nivel -> nivel.getCodigo().equals(codigoNivel)).findFirst().orElseThrow().getId());
    }

    protected List<Integer> agentesDelNivel(String codigoNivel) {
        return transaccion.execute(estado -> repositorioNivel.listarTodos().stream()
                .filter(nivel -> nivel.getCodigo().equals(codigoNivel)).findFirst().orElseThrow()
                .getAgentes().stream().map(AgenteSoporte::getId).toList());
    }

    protected void deshabilitar(int idAgente) {
        transaccion.executeWithoutResult(estado -> {
            AgenteSoporte agente = (AgenteSoporte) repositorioEmpleado.buscarPorId(idAgente).orElseThrow();
            agente.deshabilitar();
            repositorioEmpleado.actualizar(agente);
        });
    }

    protected int idCategoria(String token, String nombre) throws Exception {
        for (JsonNode categoria : leer(token, RUTA_TICKETS + "/categorias")) {
            if (categoria.get("nombre").asText().equals(nombre)) {
                return categoria.get("id").asInt();
            }
        }
        throw new IllegalStateException("No existe la categoria " + nombre);
    }

    protected Map<String, Object> datosTicket(int idSitio, int idCategoria, String descripcion) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("idSitioWeb", idSitio);
        cuerpo.put("idCategoria", idCategoria);
        cuerpo.put("descripcion", descripcion);
        return cuerpo;
    }

    protected ResultActions radicar(String token, Map<String, Object> cuerpo) throws Exception {
        var peticion = post(RUTA_TICKETS).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cuerpo));
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    protected int crearSitio(String token, String nombre) throws Exception {
        String cuerpo = mvc.perform(post("/api/sitios-web").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(json.writeValueAsString(Map.of("nombre", nombre, "plataforma", "UNIX",
                                "idPaquete", 2, "idPlan", 2))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("id").asInt();
    }

    protected int radicarEn(String token, int idSitio, String categoria) throws Exception {
        String cuerpo = radicar(token, datosTicket(idSitio, idCategoria(token, categoria),
                "El servicio presenta fallas desde hace horas"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("id").asInt();
    }

    protected JsonNode radicarDeLaura(String categoria) throws Exception {
        String token = laura();
        String cuerpo = radicar(token, datosTicket(idSitioLaura(token), idCategoria(token, categoria),
                "El servicio presenta fallas desde hace horas"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo);
    }
}
