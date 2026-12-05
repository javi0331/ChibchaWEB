package co.edu.udistrital.chibchaweb.mod04.integracion;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;

public interface PasarelaPago {

    RespuestaPasarela cargar(TarjetaCredito tarjeta, Dinero monto, String referencia);

    RespuestaPasarela consultarEstado(String referencia);
}
