package co.edu.udistrital.chibchaweb.mod09.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CuentaUsuarioTest {

    private static final int MAXIMO = 5;

    private CuentaUsuario cuenta;
    private FechaHora ahora;

    @BeforeEach
    void preparar() {
        cuenta = new CuentaUsuario("a@b.co", "hash-correcto", "sal", 1, TipoTitular.CONTRATANTE,
                new Rol("CLIENTE", "Cliente", null));
        ahora = new FechaHora(new Fecha(2026, 12, 1), 10, 0, 0);
    }

    @Test
    void elQuintoIntentoFallidoBloqueaLaCuenta() {
        for (int i = 1; i < MAXIMO; i++) {
            cuenta.registrarIntentoFallido(MAXIMO);
            assertEquals(EstadoCuenta.ACTIVA, cuenta.getEstado());
            assertEquals(i, cuenta.getIntentosFallidos());
        }
        cuenta.registrarIntentoFallido(MAXIMO);
        assertEquals(EstadoCuenta.BLOQUEADA, cuenta.getEstado());
        assertEquals(MAXIMO, cuenta.getIntentosFallidos());
    }

    @Test
    void unaCuentaBloqueadaNoSigueSumandoIntentos() {
        for (int i = 0; i < MAXIMO + 3; i++) {
            cuenta.registrarIntentoFallido(MAXIMO);
        }
        assertEquals(MAXIMO, cuenta.getIntentosFallidos());
    }

    @Test
    void unaCuentaInactivaNoCuentaIntentos() {
        cuenta.desactivar();
        cuenta.registrarIntentoFallido(MAXIMO);
        assertEquals(0, cuenta.getIntentosFallidos());
        assertEquals(EstadoCuenta.INACTIVA, cuenta.getEstado());
    }

    @Test
    void iniciarSesionReiniciaLosIntentosYRegistraElAcceso() {
        cuenta.registrarIntentoFallido(MAXIMO);
        cuenta.registrarIntentoFallido(MAXIMO);
        Sesion sesion = cuenta.iniciarSesion("token", ahora, ahora.sumarMinutos(15));
        assertEquals(0, cuenta.getIntentosFallidos());
        assertEquals(ahora, cuenta.getFechaUltimoAcceso());
        assertTrue(cuenta.getSesiones().contains(sesion));
        assertNotNull(sesion.getVencimiento());
    }

    @Test
    void soloUnaCuentaActivaPuedeIniciarSesion() {
        for (int i = 0; i < MAXIMO; i++) {
            cuenta.registrarIntentoFallido(MAXIMO);
        }
        assertThrows(IllegalStateException.class, () -> cuenta.iniciarSesion("t", ahora, ahora.sumarMinutos(15)));
        CuentaUsuario inactiva = new CuentaUsuario("c@d.co", "h", "s", 2, TipoTitular.EMPLEADO,
                new Rol("EMPLEADO", "Empleado", null));
        inactiva.desactivar();
        assertThrows(IllegalStateException.class, () -> inactiva.iniciarSesion("t", ahora, ahora.sumarMinutos(15)));
    }

    @Test
    void comparaElHashSinAceptarNulos() {
        assertTrue(cuenta.coincideContrasenia("hash-correcto"));
        assertFalse(cuenta.coincideContrasenia("otro"));
        assertFalse(cuenta.coincideContrasenia(null));
    }

    @Test
    void cerrarSesionMarcaElCierreDeLaSesionIndicada() {
        Sesion sesion = cuenta.iniciarSesion("token", ahora, ahora.sumarMinutos(15));
        cuenta.cerrarSesion("token", ahora.sumarMinutos(1));
        assertEquals(ahora.sumarMinutos(1), sesion.getCierre());
    }
}
