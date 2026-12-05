package co.edu.udistrital.chibchaweb.mod04.integracion;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.externo.ApiPasarelaPagos;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class AdaptadorPasarelaPago implements PasarelaPago {

    private static final String SEPARADOR = "\\|";
    private static final String CODIGO_APROBADO = "00";
    private static final String CODIGO_EN_VERIFICACION = "09";
    private static final String CODIGO_ILEGIBLE = "96";

    private final String urlServicio;
    private final String identificadorComercio;
    private final ApiPasarelaPagos apiExterna;

    public AdaptadorPasarelaPago(
            @Value("${chibchaweb.pasarela.url-servicio:https://pasarela.simulada.chibchaweb.local}") String urlServicio,
            @Value("${chibchaweb.pasarela.identificador-comercio:CHIBCHAWEB-SIM}") String identificadorComercio,
            ApiPasarelaPagos apiExterna) {
        if (urlServicio == null || !urlServicio.startsWith("https://")) {
            throw new IllegalArgumentException("La URL de la pasarela debe usar HTTPS.");
        }
        if (identificadorComercio == null || identificadorComercio.isBlank()) {
            throw new IllegalArgumentException("Indica el identificador de comercio de la pasarela.");
        }
        if (apiExterna == null) {
            throw new IllegalArgumentException("Indica la API de la pasarela.");
        }
        this.urlServicio = urlServicio;
        this.identificadorComercio = identificadorComercio;
        this.apiExterna = apiExterna;
    }

    @Override
    public RespuestaPasarela cargar(TarjetaCredito tarjeta, Dinero monto, String referencia) {
        if (tarjeta == null || monto == null || referencia == null || referencia.isBlank()) {
            throw new IllegalArgumentException("El cargo requiere tarjeta, monto y referencia.");
        }
        String respuesta = apiExterna.autorizarCargo(tarjeta.obtenerNumeroCompleto(), tarjeta.getMesVencimiento(),
                tarjeta.getAnioVencimiento(), monto.getMonto().doubleValue(), monto.getCodigoMoneda(), referencia,
                identificadorComercio);
        return interpretar(respuesta);
    }

    @Override
    public RespuestaPasarela consultarEstado(String referencia) {
        if (referencia == null || referencia.isBlank()) {
            throw new IllegalArgumentException("Indica la referencia de la transacción.");
        }
        return interpretar(apiExterna.consultarTransaccion(referencia, identificadorComercio));
    }

    private RespuestaPasarela interpretar(String respuestaProveedor) {
        String[] partes = respuestaProveedor == null ? new String[0] : respuestaProveedor.split(SEPARADOR, -1);
        if (partes.length != 3 || partes[0].isBlank()) {
            return new RespuestaPasarela(EstadoPago.EN_VERIFICACION, null, CODIGO_ILEGIBLE,
                    "La respuesta de la pasarela no se pudo interpretar; el cargo queda en verificación.");
        }
        return traducirRespuesta(partes[0], partes[1].isBlank() ? null : partes[1], partes[2]);
    }

    private RespuestaPasarela traducirRespuesta(String codigoRespuesta, String codigoAutorizacion, String mensaje) {
        if (CODIGO_APROBADO.equals(codigoRespuesta)) {
            if (codigoAutorizacion == null) {
                return new RespuestaPasarela(EstadoPago.EN_VERIFICACION, null, CODIGO_ILEGIBLE,
                        "La pasarela aprobó sin código de autorización; el cargo queda en verificación.");
            }
            return new RespuestaPasarela(EstadoPago.APROBADO, codigoAutorizacion, codigoRespuesta, mensaje);
        }
        if (CODIGO_EN_VERIFICACION.equals(codigoRespuesta)) {
            return new RespuestaPasarela(EstadoPago.EN_VERIFICACION, null, codigoRespuesta, mensaje);
        }
        return new RespuestaPasarela(EstadoPago.RECHAZADO, null, codigoRespuesta, mensaje);
    }
}
