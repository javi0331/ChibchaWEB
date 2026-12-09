package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioPermiso;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioRol;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasempleado;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorEmpleadoTest {

    private static final String RUTA = "/api/empleados";
    private static final String CONTRASENIA = "Inicial2026ok";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private RepositorioRol repositorioRol;

    @Autowired
    private RepositorioPermiso repositorioPermiso;

    @Autowired
    private ServicioControlAcceso servicioControlAcceso;

    private String entrar(String correo, String contrasenia) throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", correo, "contrasenia", contrasenia))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(cuerpo).get("token").asText();
    }

    private String admin() throws Exception {
        return entrar("andres.mora@chibchaweb.com", "Chibcha2026*");
    }

    private Map<String, Object> datos(String documento, String correo) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("tipoDocumento", "CC");
        cuerpo.put("numeroDocumento", documento);
        cuerpo.put("nombres", "Sara");
        cuerpo.put("apellidos", "Rojas");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+573001112233");
        cuerpo.put("cargo", "Analista");
        cuerpo.put("area", "Operaciones");
        cuerpo.put("fechaIngreso", "2026-03-01");
        cuerpo.put("contrasenia", CONTRASENIA);
        return cuerpo;
    }

    private Map<String, Object> datosAgente(String documento, String correo) {
        Map<String, Object> cuerpo = datos(documento, correo);
        cuerpo.remove("cargo");
        cuerpo.put("especialidad", "DNS");
        return cuerpo;
    }

    private ResultActions enviar(String ruta, String token, Map<String, Object> cuerpo) throws Exception {
        var peticion = post(ruta).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(cuerpo));
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    @Test
    void elAdministradorCreaUnEmpleadoYEstePuedeEntrar() throws Exception {
        String respuesta = enviar(RUTA, admin(), datos("6000000001", "Sara.Uno@Chibcha.co"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombreUsuario").value("sara.uno@chibcha.co"))
                .andExpect(jsonPath("$.rol").value("EMPLEADO"))
                .andExpect(jsonPath("$.cargo").value("Analista"))
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andReturn().getResponse().getContentAsString();
        assertFalse(respuesta.contains(CONTRASENIA));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", "sara.uno@chibcha.co",
                                "contrasenia", CONTRASENIA))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("EMPLEADO"));
    }

    @Test
    void creaUnResponsableFinancieroUnAdministradorYRechazaRolesInexistentes() throws Exception {
        String admin = admin();
        Map<String, Object> financiero = datos("6000000002", "financiero@chibcha.co");
        financiero.put("rol", "responsable_financiero");
        enviar(RUTA, admin, financiero).andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("RESPONSABLE_FINANCIERO"));
        Map<String, Object> inexistente = datos("6000000003", "escalada@chibcha.co");
        inexistente.put("rol", "SUPERUSUARIO");
        enviar(RUTA, admin, inexistente).andExpect(status().isBadRequest());
        Map<String, Object> agenteSinEspecialidad = datos("6000000003", "escalada@chibcha.co");
        agenteSinEspecialidad.put("rol", "AGENTE_SOPORTE");
        enviar(RUTA, admin, agenteSinEspecialidad).andExpect(status().isBadRequest());
        Map<String, Object> administrador = datos("6000000003", "otro.admin@chibcha.co");
        administrador.put("rol", "ADMINISTRADOR");
        enviar(RUTA, admin, administrador).andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", "otro.admin@chibcha.co",
                                "contrasenia", CONTRASENIA))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("ADMINISTRADOR"));
    }

    @Test
    void elAgenteQuedaEnElNivelInicialElegidoYUnNivelInexistenteNoDejaNada() throws Exception {
        String admin = admin();
        Map<String, Object> conNivel = datosAgente("6000000020", "agente.nivel@chibcha.co");
        conNivel.put("idNivel", 2);
        enviar(RUTA + "/agentes-soporte", admin, conNivel).andExpect(status().isCreated());
        Map<String, Object> malNivel = datosAgente("6000000021", "agente.mal@chibcha.co");
        malNivel.put("idNivel", 999);
        enviar(RUTA + "/agentes-soporte", admin, malNivel).andExpect(status().isNotFound());
        enviar(RUTA + "/agentes-soporte", admin, datosAgente("6000000021", "agente.mal@chibcha.co"))
                .andExpect(status().isCreated());
    }

    @Test
    void creaUnAgenteDeSoporteConRolYCargoFijos() throws Exception {
        enviar(RUTA + "/agentes-soporte", admin(), datosAgente("6000000004", "agente.uno@chibcha.co"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("AGENTE_SOPORTE"))
                .andExpect(jsonPath("$.cargo").value("Agente de soporte técnico"))
                .andExpect(jsonPath("$.especialidad").value("DNS"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("correo", "agente.uno@chibcha.co",
                                "contrasenia", CONTRASENIA))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("AGENTE_SOPORTE"));
    }

    @Test
    void rechazaDocumentoYaRegistradoYCorreoYaRegistradoSinDejarHuerfanos() throws Exception {
        String admin = admin();
        enviar(RUTA, admin, datos("6000000005", "cinco@chibcha.co")).andExpect(status().isCreated());
        enviar(RUTA, admin, datos("6000000005", "cinco.otro@chibcha.co")).andExpect(status().isConflict());
        enviar(RUTA, admin, datos("6000000006", "CINCO@chibcha.co")).andExpect(status().isConflict());
        enviar(RUTA, admin, datos("6000000006", "seis@chibcha.co")).andExpect(status().isCreated());
    }

    @Test
    void unaContraseniaDebilNoDejaEmpleadoSinCuenta() throws Exception {
        String admin = admin();
        Map<String, Object> debil = datos("6000000007", "siete@chibcha.co");
        debil.put("contrasenia", "corta");
        enviar(RUTA, admin, debil).andExpect(status().isBadRequest());
        enviar(RUTA, admin, datos("6000000007", "siete@chibcha.co")).andExpect(status().isCreated());
    }

    @Test
    void validaLosDatosDeEntrada() throws Exception {
        String admin = admin();
        Map<String, Object> cuerpo = datos("6000000008", "ocho@chibcha.co");
        cuerpo.put("fechaIngreso", "2999-01-01");
        enviar(RUTA, admin, cuerpo).andExpect(status().isBadRequest());
        cuerpo.put("fechaIngreso", "no-es-fecha");
        enviar(RUTA, admin, cuerpo).andExpect(status().isBadRequest());
        cuerpo.put("fechaIngreso", "2026-03-01");
        cuerpo.put("correo", "sin-arroba");
        enviar(RUTA, admin, cuerpo).andExpect(status().isBadRequest());
        cuerpo.put("correo", "ocho@chibcha.co");
        cuerpo.put("nombres", "x".repeat(81));
        enviar(RUTA, admin, cuerpo).andExpect(status().isBadRequest());
    }

    @Test
    void soloQuienTienePermisoPuedeCrearEmpleados() throws Exception {
        enviar(RUTA, null, datos("6000000009", "nueve@chibcha.co")).andExpect(status().isUnauthorized());
        enviar(RUTA, entrar("laura.gomez@correo.co", "Chibcha2026*"), datos("6000000009", "nueve@chibcha.co"))
                .andExpect(status().isForbidden());
        enviar(RUTA, admin(), datos("6000000010", "diez@chibcha.co")).andExpect(status().isCreated());
        String empleado = entrar("diez@chibcha.co", CONTRASENIA);
        enviar(RUTA, empleado, datos("6000000009", "nueve@chibcha.co")).andExpect(status().isForbidden());
        enviar(RUTA + "/agentes-soporte", empleado, datosAgente("6000000009", "nueve@chibcha.co"))
                .andExpect(status().isForbidden());
    }

    private ResultActions consultar(String ruta, String token) throws Exception {
        var peticion = get(ruta);
        if (token != null) {
            peticion = peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion);
    }

    @Test
    void listaYFiltraEmpleadosSinExponerDocumentosNiCredenciales() throws Exception {
        String admin = admin();
        enviar(RUTA, admin, datos("6200000001", "lista.uno@chibcha.co")).andExpect(status().isCreated());
        enviar(RUTA + "/agentes-soporte", admin, datosAgente("6200000002", "lista.dos@chibcha.co"))
                .andExpect(status().isCreated());
        String cuerpo = consultar(RUTA + "?nombre=sara&cargo=Analista", admin).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.correo == 'lista.uno@chibcha.co')]").exists())
                .andExpect(jsonPath("$[?(@.correo == 'lista.dos@chibcha.co')]").isEmpty())
                .andReturn().getResponse().getContentAsString();
        assertFalse(cuerpo.contains("6200000001"));
        assertFalse(cuerpo.toLowerCase().contains("contrasenia"));
        assertFalse(cuerpo.toLowerCase().contains("hash"));
        consultar(RUTA + "?documento=6200000002", admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].especialidad").value("DNS"))
                .andExpect(jsonPath("$[0].habilitado").value(true));
        consultar(RUTA + "?estado=INACTIVO", admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        consultar(RUTA + "?tamanio=1&pagina=1", admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        consultar(RUTA + "?nombre=%25", admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void consultaUnEmpleadoPorIdYRechazaParametrosInvalidos() throws Exception {
        String admin = admin();
        String creado = enviar(RUTA, admin, datos("6200000003", "detalle@chibcha.co")).andReturn()
                .getResponse().getContentAsString();
        int id = json.readTree(creado).get("id").asInt();
        consultar(RUTA + "/" + id, admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("detalle@chibcha.co"))
                .andExpect(jsonPath("$.especialidad").doesNotExist());
        consultar(RUTA + "/999999", admin).andExpect(status().isNotFound());
        consultar(RUTA + "?pagina=0", admin).andExpect(status().isBadRequest());
        consultar(RUTA + "?tamanio=500", admin).andExpect(status().isBadRequest());
        consultar(RUTA + "?estado=OTRO", admin).andExpect(status().isBadRequest());
    }

    @Test
    void laConsultaDeEmpleadosExigePermisoDeAdministrador() throws Exception {
        consultar(RUTA, null).andExpect(status().isUnauthorized());
        consultar(RUTA, entrar("laura.gomez@correo.co", "Chibcha2026*")).andExpect(status().isForbidden());
        enviar(RUTA, admin(), datos("6200000004", "sin.permiso@chibcha.co")).andExpect(status().isCreated());
        String empleado = entrar("sin.permiso@chibcha.co", CONTRASENIA);
        consultar(RUTA, empleado).andExpect(status().isForbidden());
        consultar(RUTA + "/1", empleado).andExpect(status().isForbidden());
    }

    @Test
    void soloUnAdministradorCreaAdministradoresAunqueOtroRolTengaGestionarEmpleados() throws Exception {
        Rol gestor = new Rol("GESTOR_EMPLEADOS", "Gestiona empleados sin ser administrador", null);
        repositorioPermiso.listarTodos().stream()
                .filter(permiso -> permiso.getCodigo().equals(CodigosPermiso.GESTIONAR_EMPLEADOS))
                .forEach(gestor::agregarPermiso);
        repositorioRol.guardar(gestor);
        servicioControlAcceso.crearCuenta(990001, TipoTitular.EMPLEADO, "gestor@chibcha.co", CONTRASENIA,
                "GESTOR_EMPLEADOS");
        String token = entrar("gestor@chibcha.co", CONTRASENIA);
        Map<String, Object> pedido = datos("6000000030", "admin.por.gestor@chibcha.co");
        pedido.put("rol", "ADMINISTRADOR");
        enviar(RUTA, token, pedido).andExpect(status().isForbidden());
        enviar(RUTA, token, datos("6000000031", "empleado.por.gestor@chibcha.co")).andExpect(status().isCreated());
        enviar(RUTA, admin(), pedido).andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"));
    }
}
