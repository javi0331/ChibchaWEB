package co.edu.udistrital.chibchaweb.mod09.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CuentaUsuarioRecuperacionTest {

    private CuentaUsuario cuenta;
    private FechaHora ahora;

    @BeforeEach
    void preparar() {
        cuenta = new CuentaUsuario("a@b.co", "hash-viejo", "sal-vieja", 1, TipoTitular.CONTRATANTE,
                new Rol("CLIENTE", "Cliente", null));
        ahora = new FechaHora(new Fecha(2026, 12, 1), 10, 0, 0);
    }

    @Test
    void encuentraElTokenVigenteSoloPorSuValorExacto() {
        cuenta.agregarToken(new TokenRecuperacion("valor", ahora.sumarMinutos(30)));
        assertTrue(cuenta.obtenerTokenVigente("valor", ahora).isPresent());
        assertTrue(cuenta.obtenerTokenVigente("otro", ahora).isEmpty());
        assertTrue(cuenta.obtenerTokenVigente(null, ahora).isEmpty());
    }

    @Test
    void noDevuelveUnTokenVencidoNiUsado() {
        TokenRecuperacion usado = new TokenRecuperacion("usado", ahora.sumarMinutos(30));
        cuenta.agregarToken(usado);
        usado.marcarUsado();
        cuenta.agregarToken(new TokenRecuperacion("vencido", ahora.sumarMinutos(30)));
        assertTrue(cuenta.obtenerTokenVigente("usado", ahora).isEmpty());
        assertTrue(cuenta.obtenerTokenVigente("vencido", ahora.sumarMinutos(30)).isEmpty());
    }

    @Test
    void unTokenNuevoInvalidaLosAnteriores() {
        cuenta.agregarToken(new TokenRecuperacion("uno", ahora.sumarMinutos(30)));
        cuenta.agregarToken(new TokenRecuperacion("dos", ahora.sumarMinutos(30)));
        assertTrue(cuenta.obtenerTokenVigente("uno", ahora).isEmpty());
        assertTrue(cuenta.obtenerTokenVigente("dos", ahora).isPresent());
        assertEquals(2, cuenta.getTokens().size());
    }

    @Test
    void cambiarLaContraseniaDesbloqueaYReiniciaIntentos() {
        for (int i = 0; i < 5; i++) {
            cuenta.registrarIntentoFallido(5);
        }
        assertEquals(EstadoCuenta.BLOQUEADA, cuenta.getEstado());
        cuenta.cambiarContrasenia("hash-nuevo", "sal-nueva");
        assertEquals(EstadoCuenta.ACTIVA, cuenta.getEstado());
        assertEquals(0, cuenta.getIntentosFallidos());
        assertEquals("hash-nuevo", cuenta.getHashContrasenia());
        assertEquals("sal-nueva", cuenta.getSal());
        assertTrue(cuenta.coincideContrasenia("hash-nuevo"));
        assertFalse(cuenta.coincideContrasenia("hash-viejo"));
    }

    @Test
    void cambiarLaContraseniaNoReactivaUnaCuentaInactiva() {
        cuenta.desactivar();
        cuenta.cambiarContrasenia("hash-nuevo", "sal-nueva");
        assertEquals(EstadoCuenta.INACTIVA, cuenta.getEstado());
    }
}
