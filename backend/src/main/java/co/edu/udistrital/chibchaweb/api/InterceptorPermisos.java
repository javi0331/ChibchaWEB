package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioAutenticacion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class InterceptorPermisos implements HandlerInterceptor {

    public static final String MENSAJE_SIN_PERMISO = "No tienes permiso para realizar esta operación.";
    public static final String MENSAJE_SIN_SESION = "Debes iniciar sesión.";

    private final ServicioAutenticacion servicioAutenticacion;

    public InterceptorPermisos(ServicioAutenticacion servicioAutenticacion) {
        this.servicioAutenticacion = servicioAutenticacion;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod metodo)) {
            return true;
        }
        if (metodo.hasMethodAnnotation(Publico.class)) {
            return true;
        }
        Object sesion = request.getAttribute(FiltroSesion.ATRIBUTO_SESION);
        if (!(sesion instanceof String identificador)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, MENSAJE_SIN_SESION);
        }
        if (metodo.hasMethodAnnotation(SoloSesion.class)) {
            return true;
        }
        RequierePermiso requisito = metodo.getMethodAnnotation(RequierePermiso.class);
        if (requisito != null) {
            for (String codigo : requisito.value()) {
                if (Boolean.TRUE.equals(servicioAutenticacion.verificarPermiso(identificador, codigo))) {
                    return true;
                }
            }
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, MENSAJE_SIN_PERMISO);
    }
}
