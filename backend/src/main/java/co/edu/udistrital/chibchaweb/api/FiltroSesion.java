package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.servicio.ExcepcionAutenticacion;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioAutenticacion;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Component
public class FiltroSesion extends OncePerRequestFilter {

    public static final String ATRIBUTO_CUENTA = "chibchaweb.cuentaUsuario";
    public static final String ATRIBUTO_SESION = "chibchaweb.identificadorSesion";

    private static final String PREFIJO_BEARER = "Bearer ";
    private static final String RUTA_API = "/api/";
    private static final String RUTA_INICIO_SESION = "/api/auth/login";
    private static final String RUTA_REGISTRO_CLIENTE = "/api/clientes/registro";
    private static final String RUTA_RECUPERACION = "/api/auth/recuperacion";
    private static final String RUTA_RESTABLECER = "/api/auth/restablecer";

    private final ServicioAutenticacion servicioAutenticacion;
    private final ObjectMapper objectMapper;

    public FiltroSesion(ServicioAutenticacion servicioAutenticacion, ObjectMapper objectMapper) {
        this.servicioAutenticacion = servicioAutenticacion;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        return !ruta.startsWith(RUTA_API)
                || ruta.equals(RUTA_INICIO_SESION)
                || (ruta.equals(RUTA_REGISTRO_CLIENTE) && "POST".equalsIgnoreCase(request.getMethod()))
                || ((ruta.equals(RUTA_RECUPERACION) || ruta.equals(RUTA_RESTABLECER))
                        && "POST".equalsIgnoreCase(request.getMethod()))
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String encabezado = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (encabezado == null || !encabezado.startsWith(PREFIJO_BEARER)) {
            rechazar(response, "Debes iniciar sesión.");
            return;
        }
        String identificador = encabezado.substring(PREFIJO_BEARER.length()).trim();
        Optional<CuentaUsuario> cuenta = servicioAutenticacion.consultarSesion(identificador);
        if (cuenta.isEmpty()) {
            rechazar(response, ExcepcionAutenticacion.SESION_INVALIDA);
            return;
        }
        request.setAttribute(ATRIBUTO_CUENTA, cuenta.get());
        request.setAttribute(ATRIBUTO_SESION, identificador);
        chain.doFilter(request, response);
    }

    private void rechazar(HttpServletResponse response, String mensaje) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), new RespuestaError(mensaje));
    }
}
