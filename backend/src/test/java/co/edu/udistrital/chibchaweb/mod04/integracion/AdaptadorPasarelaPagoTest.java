package co.edu.udistrital.chibchaweb.mod04.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.externo.ApiPasarelaPagos;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdaptadorPasarelaPagoTest {

    private static final String URL = "https://pasarela.simulada.chibchaweb.local";
    private static final String COMERCIO = "CHIBCHAWEB-PRUEBA";
    private static final Dinero MONTO = new Dinero(new BigDecimal("139900.00"), "COP");

    private AdaptadorPasarelaPago adaptador;

    @BeforeEach
    void preparar() {
        adaptador = new AdaptadorPasarelaPago(URL, COMERCIO, new ApiPasarelaPagos());
    }

    private TarjetaVisa tarjeta(String numero) {
        return new TarjetaVisa(numero, "Ana Perez", 12, 2030);
    }

    @Test
    void traduceUnCargoAprobado() {
        RespuestaPasarela respuesta = adaptador.cargar(tarjeta("4111111111111111"), MONTO, "REF-1");
        assertEquals(EstadoPago.APROBADO, respuesta.getEstado());
        assertTrue(respuesta.esAprobada());
        assertTrue(respuesta.esDefinitiva());
        assertEquals("00", respuesta.getCodigoRespuesta());
        assertTrue(respuesta.getCodigoAutorizacion().startsWith("AUT"));
    }

    @Test
    void traduceUnCargoRechazado() {
        RespuestaPasarela respuesta = adaptador.cargar(tarjeta("4000000000000002"), MONTO, "REF-2");
        assertEquals(EstadoPago.RECHAZADO, respuesta.getEstado());
        assertFalse(respuesta.esAprobada());
        assertTrue(respuesta.esDefinitiva());
        assertEquals("51", respuesta.getCodigoRespuesta());
        assertNull(respuesta.getCodigoAutorizacion());
    }

    @Test
    void traduceUnCargoEnVerificacionYLoResuelveLaConsulta() {
        RespuestaPasarela inicial = adaptador.cargar(tarjeta("4000000000009999"), MONTO, "REF-3");
        assertEquals(EstadoPago.EN_VERIFICACION, inicial.getEstado());
        assertFalse(inicial.esDefinitiva());
        assertFalse(inicial.esAprobada());
        assertEquals(EstadoPago.EN_VERIFICACION, adaptador.consultarEstado("REF-3").getEstado());
        RespuestaPasarela resuelta = adaptador.consultarEstado("REF-3");
        assertEquals(EstadoPago.APROBADO, resuelta.getEstado());
        assertNull(inicial.getCodigoAutorizacion());
    }

    @Test
    void laMismaReferenciaNoCobraDosVecesYDevuelveElMismoResultado() {
        RespuestaPasarela primera = adaptador.cargar(tarjeta("4111111111111111"), MONTO, "REF-4");
        RespuestaPasarela segunda = adaptador.cargar(tarjeta("4111111111111111"), MONTO, "REF-4");
        assertEquals(primera.getCodigoAutorizacion(), segunda.getCodigoAutorizacion());
        assertEquals(primera.getEstado(), segunda.getEstado());
    }

    @Test
    void enviaElMontoComoRealEnElBordeYElComercioConfigurado() {
        ApiPasarelaPagos api = mock(ApiPasarelaPagos.class);
        when(api.autorizarCargo(any(), any(), any(), org.mockito.ArgumentMatchers.anyDouble(), any(), any(), any()))
                .thenReturn("00|AUT000001|Aprobada");
        new AdaptadorPasarelaPago(URL, COMERCIO, api).cargar(tarjeta("4111111111111111"), MONTO, "REF-5");
        verify(api).autorizarCargo(eq("4111111111111111"), eq(12), eq(2030), eq(139900.0), eq("COP"), eq("REF-5"),
                eq(COMERCIO));
    }

    @Test
    void unaRespuestaIlegibleQuedaEnVerificacion() {
        ApiPasarelaPagos api = mock(ApiPasarelaPagos.class);
        when(api.consultarTransaccion("REF-6", COMERCIO)).thenReturn("basura");
        when(api.autorizarCargo(any(), any(), any(), org.mockito.ArgumentMatchers.anyDouble(), any(), any(), any()))
                .thenReturn("00||Aprobada sin codigo");
        AdaptadorPasarelaPago conApiRota = new AdaptadorPasarelaPago(URL, COMERCIO, api);
        assertEquals(EstadoPago.EN_VERIFICACION, conApiRota.consultarEstado("REF-6").getEstado());
        assertEquals(EstadoPago.EN_VERIFICACION,
                conApiRota.cargar(tarjeta("4111111111111111"), MONTO, "REF-7").getEstado());
    }

    @Test
    void validaLaConfiguracionYLosArgumentos() {
        assertThrows(IllegalArgumentException.class, () -> new AdaptadorPasarelaPago("http://x", COMERCIO, new ApiPasarelaPagos()));
        assertThrows(IllegalArgumentException.class, () -> new AdaptadorPasarelaPago(URL, " ", new ApiPasarelaPagos()));
        assertThrows(IllegalArgumentException.class, () -> adaptador.cargar(null, MONTO, "REF"));
        assertThrows(IllegalArgumentException.class, () -> adaptador.consultarEstado(" "));
    }
}
