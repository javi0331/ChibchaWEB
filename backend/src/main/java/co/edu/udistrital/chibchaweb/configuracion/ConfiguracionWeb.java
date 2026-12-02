package co.edu.udistrital.chibchaweb.configuracion;

import co.edu.udistrital.chibchaweb.api.InterceptorPermisos;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ConfiguracionWeb implements WebMvcConfigurer {

    private final InterceptorPermisos interceptorPermisos;

    public ConfiguracionWeb(InterceptorPermisos interceptorPermisos) {
        this.interceptorPermisos = interceptorPermisos;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(interceptorPermisos).addPathPatterns("/api/**");
    }
}
