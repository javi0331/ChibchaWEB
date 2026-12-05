package co.edu.udistrital.chibchaweb.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasbajacobros;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class ControladorBajaPorCobrosTest extends BaseApiSolicitudes {

    private static final String PERFIL = "/api/clientes/mi-perfil";

    private String financiero() throws Exception {
        String correo = "bruno.finanzas@chibcha.co";
        try {
            return entrar(correo, CONTRASENIA);
        } catch (AssertionError e) {
            Map<String, Object> empleado = new LinkedHashMap<>();
            empleado.put("tipoDocumento", "CC");
            empleado.put("numeroDocumento", "6300000001");
            empleado.put("nombres", "Bruno");
            empleado.put("apellidos", "Finanzas");
            empleado.put("correo", correo);
            empleado.put("telefono", "+573001112255");
            empleado.put("cargo", "Analista de cobros");
            empleado.put("area", "Financiera");
            empleado.put("fechaIngreso", "2026-03-01");
            empleado.put("rol", "RESPONSABLE_FINANCIERO");
            empleado.put("contrasenia", CONTRASENIA);
            mvc.perform(post("/api/empleados").contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", "Bearer " + administrador())
                            .content(json.writeValueAsString(empleado)))
                    .andExpect(status().isCreated());
            return entrar(correo, CONTRASENIA);
        }
    }

    private void crearSitio(String token, String nombre) throws Exception {
        mvc.perform(post("/api/sitios-web").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + token)
                        .content(json.writeValueAsString(Map.of("nombre", nombre, "plataforma", "UNIX",
                                "idPaquete", 2, "idPlan", 2))))
                .andExpect(status().isCreated());
    }

    @Test
    void laOrdenPendienteImpideLaBajaYSoloAfectaAlPagador() throws Exception {
        registrarClienteNuevo("8300000001", "con.orden@baja.co");
        registrarClienteNuevo("8300000002", "sin.orden@baja.co");
        String conOrden = entrar("con.orden@baja.co", CONTRASENIA);
        String sinOrden = entrar("sin.orden@baja.co", CONTRASENIA);
        crearSitio(conOrden, "tiendabaja");
        mvc.perform(post("/api/cobros/ciclo").param("fecha", LocalDate.now(ZoneOffset.UTC).toString())
                        .header("Authorization", "Bearer " + financiero()))
                .andExpect(status().isOk());

        mvc.perform(delete(PERFIL).header("Authorization", "Bearer " + conOrden))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(
                        "No puedes darte de baja mientras tengas órdenes de cobro pendientes o pagos en verificación."));
        mvc.perform(delete(PERFIL).header("Authorization", "Bearer " + sinOrden))
                .andExpect(status().isNoContent());
    }
}
