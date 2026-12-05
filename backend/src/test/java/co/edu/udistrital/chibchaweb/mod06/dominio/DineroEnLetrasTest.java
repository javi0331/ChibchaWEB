package co.edu.udistrital.chibchaweb.mod06.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class DineroEnLetrasTest {

    private String letras(String monto) {
        return new Dinero(new BigDecimal(monto), "COP").enLetras();
    }

    @Test
    void escribeLosValoresDelEjemplo() {
        assertEquals("QUINIENTOS VEINTITRÉS MIL SEISCIENTOS PESOS M/CTE", letras("523600"));
        assertEquals("UN MILLÓN CUATROCIENTOS VEINTIDÓS MIL PESOS M/CTE", letras("1422000"));
        assertEquals("UN MILLÓN DOSCIENTOS MIL PESOS M/CTE", letras("1200000"));
    }

    @Test
    void manejaApocopesYCasosBorde() {
        assertEquals("UN PESO M/CTE", letras("1"));
        assertEquals("CERO PESOS M/CTE", letras("0"));
        assertEquals("CIEN PESOS M/CTE", letras("100"));
        assertEquals("CIENTO UN PESOS M/CTE", letras("101"));
        assertEquals("VEINTIÚN MIL PESOS M/CTE", letras("21000"));
        assertEquals("MIL PESOS M/CTE", letras("1000"));
        assertEquals("UN MILLÓN DE PESOS M/CTE", letras("1000000"));
        assertEquals("DOS MILLONES DE PESOS M/CTE", letras("2000000"));
        assertEquals("TREINTA Y UN MILLONES QUINIENTOS MIL PESOS M/CTE", letras("31500000"));
        assertEquals("MIL MILLONES DE PESOS M/CTE", letras("1000000000"));
    }

    @Test
    void incluyeLosCentavos() {
        assertEquals("DIEZ PESOS CON UN CENTAVO M/CTE", letras("10.01"));
        assertEquals("QUINCE PESOS CON CINCUENTA CENTAVOS M/CTE", letras("15.50"));
        assertEquals("CERO PESOS CON VEINTIÚN CENTAVOS M/CTE", letras("0.21"));
    }

    @Test
    void soloAceptaPesos() {
        assertThrows(IllegalStateException.class, () -> new Dinero(new BigDecimal("5"), "USD").enLetras());
    }
}