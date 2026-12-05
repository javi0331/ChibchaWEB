package co.edu.udistrital.chibchaweb.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.MediaType;

abstract class BaseApiComisiones extends BaseApiSolicitudes {

    static final String LIQUIDACIONES = "/api/comisiones/liquidaciones";

    protected static String hoy() {
        return LocalDate.now(ZoneOffset.UTC).toString();
    }

    protected String crearEmpleado(String documento, String correo, String rol) throws Exception {
        Map<String, Object> empleado = new LinkedHashMap<>();
        empleado.put("tipoDocumento", "CC");
        empleado.put("numeroDocumento", documento);
        empleado.put("nombres", "Empleado");
        empleado.put("apellidos", "Comisiones");
        empleado.put("correo", correo);
        empleado.put("telefono", "+573001112288");
        empleado.put("cargo", "Analista financiero");
        empleado.put("area", "Financiera");
        empleado.put("fechaIngreso", "2026-03-01");
        empleado.put("rol", rol);
        empleado.put("contrasenia", CONTRASENIA);
        mvc.perform(post("/api/empleados").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + administrador())
                        .content(json.writeValueAsString(empleado)))
                .andExpect(status().isCreated());
        return entrar(correo, CONTRASENIA);
    }

    protected int distribuidorConUnPagoPendiente(String nit, String correo, String documentoCliente,
                                                 String correoCliente, String sitio) throws Exception {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("nit", nit);
        cuerpo.put("razonSocial", "Comisiones " + nit);
        cuerpo.put("nombreContacto", "Camila Torres");
        cuerpo.put("correo", correo);
        cuerpo.put("telefono", "+576011234567");
        cuerpo.put("direccion", Map.of("lineaDireccion", "Calle 100 # 15-20", "ciudad", "Bogota",
                "region", "Cundinamarca", "codigoPostal", "110111", "codigoPais", "CO"));
        cuerpo.put("beneficiarioCheque", "Beneficiario " + nit + " SAS");
        cuerpo.put("tarjeta", Map.of("franquicia", "VISA", "numero", "4111111111111111",
                "nombreTitular", "COMISIONES SAS", "mesVencimiento", 12,
                "anioVencimiento", LocalDate.now(ZoneOffset.UTC).getYear() + 2));
        cuerpo.put("contrasenia", CONTRASENIA);
        String respuesta = mvc.perform(post("/api/distribuidores").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + administrador())
                        .content(json.writeValueAsString(cuerpo)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int idDistribuidor = json.readTree(respuesta).get("id").asInt();
        int idCliente = registrarClienteNuevo(documentoCliente, correoCliente);
        asociar(idDistribuidor, idCliente);
        mvc.perform(post("/api/sitios-web").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + entrar(correoCliente, CONTRASENIA))
                        .content(json.writeValueAsString(Map.of("nombre", sitio, "plataforma", "UNIX",
                                "idPaquete", 2, "idPlan", 2))))
                .andExpect(status().isCreated());
        return idDistribuidor;
    }

    protected void cobrarYCalcular(String tokenFinanciero, String... tokensDistribuidores) throws Exception {
        mvc.perform(post("/api/cobros/ciclo?fecha=" + hoy()).header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk());
        for (String token : tokensDistribuidores) {
            int idOrden = leer(token, "/api/ordenes-cobro").get(0).get("id").asInt();
            mvc.perform(post("/api/ordenes-cobro/" + idOrden + "/cobrar")
                            .header("Authorization", "Bearer " + tokenFinanciero))
                    .andExpect(status().isOk());
        }
        mvc.perform(post("/api/comisiones/calcular?desde=" + hoy() + "&hasta=" + hoy())
                        .header("Authorization", "Bearer " + tokenFinanciero))
                .andExpect(status().isOk());
    }

    protected int idLiquidacionDe(String tokenFinanciero, int idDistribuidor) throws Exception {
        JsonNode lista = leer(tokenFinanciero, LIQUIDACIONES + "?idDistribuidor=" + idDistribuidor);
        return lista.get(0).get("id").asInt();
    }
}
