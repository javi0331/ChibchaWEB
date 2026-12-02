package co.edu.udistrital.chibchaweb.mod09.dominio;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import org.junit.jupiter.api.Test;

class TokenRecuperacionTest {

    private final FechaHora emision = new FechaHora(new Fecha(2026, 12, 1), 10, 0, 0);

    @Test
    void naceSinUsarYVigenteHastaAntesDeLaExpiracion() {
        TokenRecuperacion token = new TokenRecuperacion("h", emision.sumarMinutos(30));
        assertFalse(token.getUsado());
        assertTrue(token.estaVigente(emision));
        assertTrue(token.estaVigente(emision.sumarMinutos(29)));
    }

    @Test
    void dejaDeEstarVigenteEnElInstanteDeLaExpiracion() {
        TokenRecuperacion token = new TokenRecuperacion("h", emision.sumarMinutos(30));
        assertFalse(token.estaVigente(emision.sumarMinutos(30)));
        assertFalse(token.estaVigente(emision.sumarMinutos(31)));
    }

    @Test
    void unaVezUsadoNoEstaVigente() {
        TokenRecuperacion token = new TokenRecuperacion("h", emision.sumarMinutos(30));
        token.marcarUsado();
        assertTrue(token.getUsado());
        assertFalse(token.estaVigente(emision));
    }

    @Test
    void comparaElValorSoloSiEsIgual() {
        TokenRecuperacion token = new TokenRecuperacion("abc", emision.sumarMinutos(30));
        assertTrue(token.coincideValor("abc"));
        assertFalse(token.coincideValor("abd"));
        assertFalse(token.coincideValor(null));
    }

    @Test
    void rechazaValorOExpiracionVacios() {
        assertThrows(IllegalArgumentException.class, () -> new TokenRecuperacion(" ", emision));
        assertThrows(IllegalArgumentException.class, () -> new TokenRecuperacion(null, emision));
        assertThrows(IllegalArgumentException.class, () -> new TokenRecuperacion("h", null));
    }
}
