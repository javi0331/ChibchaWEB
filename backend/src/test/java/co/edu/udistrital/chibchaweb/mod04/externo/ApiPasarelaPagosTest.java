package co.edu.udistrital.chibchaweb.mod04.externo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ApiPasarelaPagosTest {

    private static final String COMERCIO = "COMERCIO-PRUEBA";
    private static final String APROBADA = "4111111111111111";
    private static final String SIN_FONDOS = "4000000000000002";
    private static final String NO_AUTORIZADA = "4000000000000005";
    private static final String EN_VERIFICACION = "4000000000009999";

    private ApiPasarelaPagos api;

    @BeforeEach
    void preparar() {
        api = new ApiPasarelaPagos();
    }

    private String cargar(String tarjeta, String referencia) {
        return api.autorizarCargo(tarjeta, 12, 2030, 139900.0, "COP", referencia, COMERCIO);
    }

    @Test
    void laTerminacionDeLaTarjetaDeterminaElResultado() {
        assertTrue(cargar(APROBADA, "REF-1").startsWith("00|AUT"));
        assertEquals("51||Fondos insuficientes.", cargar(SIN_FONDOS, "REF-2"));
        assertTrue(cargar(NO_AUTORIZADA, "REF-3").startsWith("05||"));
        assertTrue(cargar(EN_VERIFICACION, "REF-4").startsWith("09||"));
    }

    @Test
    void elCodigoDeAutorizacionSeDerivaDeLaReferenciaYEsRepetible() {
        String primera = cargar(APROBADA, "REF-A");
        assertEquals(primera, new ApiPasarelaPagos().autorizarCargo(APROBADA, 1, 2031, 10.0, "COP", "REF-A", COMERCIO));
        assertNotEquals(primera, cargar(APROBADA, "REF-B"));
    }

    @Test
    void laMismaReferenciaNuncaVuelveACobrar() {
        String primera = cargar(SIN_FONDOS, "REF-X");
        assertEquals(primera, api.autorizarCargo(APROBADA, 12, 2030, 500.0, "COP", "REF-X", COMERCIO));
        String aprobada = cargar(APROBADA, "REF-Y");
        assertEquals(aprobada, cargar(APROBADA, "REF-Y"));
        assertEquals(aprobada, api.consultarTransaccion("REF-Y", COMERCIO));
    }

    @Test
    void laTransaccionEnVerificacionSeResuelveEnLaSegundaConsulta() {
        cargar(EN_VERIFICACION, "REF-V");
        assertTrue(api.consultarTransaccion("REF-V", COMERCIO).startsWith("09||"));
        String segunda = api.consultarTransaccion("REF-V", COMERCIO);
        assertTrue(segunda.startsWith("00|AUT"));
        assertEquals(segunda, api.consultarTransaccion("REF-V", COMERCIO));
        assertEquals(segunda, cargar(EN_VERIFICACION, "REF-V"));
    }

    @Test
    void consultarUnaReferenciaDesconocidaDevuelveNoEncontrada() {
        assertTrue(api.consultarTransaccion("NO-EXISTE", COMERCIO).startsWith("25||"));
    }

    @Test
    void rechazaDatosInvalidosSinRevelarLaTarjeta() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> cargar("41AB", "REF-1"));
        assertTrue(!e.getMessage().contains("41AB"));
        assertThrows(IllegalArgumentException.class, () -> cargar(APROBADA, " "));
        assertThrows(IllegalArgumentException.class,
                () -> api.autorizarCargo(APROBADA, 12, 2030, 0.0, "COP", "REF-1", COMERCIO));
        assertThrows(IllegalArgumentException.class, () -> api.consultarTransaccion(null, COMERCIO));
    }
}
