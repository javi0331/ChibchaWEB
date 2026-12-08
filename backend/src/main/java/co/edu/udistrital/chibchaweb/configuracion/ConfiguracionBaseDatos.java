package co.edu.udistrital.chibchaweb.configuracion;

import javax.sql.DataSource;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;

@Configuration
public class ConfiguracionBaseDatos {

    private static final String NOMBRE_ORIGEN_DATOS = "dataSource";

    static class ConexionPerezosa implements BeanPostProcessor, Ordered {

        @Override
        public Object postProcessAfterInitialization(Object bean, String nombre) throws BeansException {
            if (bean instanceof DataSource origen && NOMBRE_ORIGEN_DATOS.equals(nombre)
                    && !(bean instanceof LazyConnectionDataSourceProxy)) {
                return new LazyConnectionDataSourceProxy(origen);
            }
            return bean;
        }

        @Override
        public int getOrder() {
            return Ordered.LOWEST_PRECEDENCE;
        }
    }

    @Bean
    public static ConexionPerezosa conexionPerezosa() {
        return new ConexionPerezosa();
    }
}
