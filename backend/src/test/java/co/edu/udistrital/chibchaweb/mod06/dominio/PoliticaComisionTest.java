package co.edu.udistrital.chibchaweb.mod06.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PoliticaComisionTest {

    private Dinero cop(String monto) {
        return new Dinero(new BigDecimal(monto), "COP");
    }

    @Test
    void laPoliticaBasicaAplicaDiezPorCiento() {
        PoliticaComision politica = new PoliticaComisionBasica();
        assertEquals(CategoriaDistribuidor.BASICO, politica.obtenerCategoria());
        assertEquals(0, new BigDecimal("0.10").compareTo(politica.obtenerTasa()));
        assertEquals(new BigDecimal("523600.00"), politica.calcular(cop("5236000")).getMonto());
    }

    @Test
    void laPoliticaPremiumAplicaQuincePorCiento() {
        PoliticaComision politica = new PoliticaComisionPremium();
        assertEquals(CategoriaDistribuidor.PREMIUM, politica.obtenerCategoria());
        assertEquals(0, new BigDecimal("0.15").compareTo(politica.obtenerTasa()));
        Dinero valor = politica.calcular(cop("9480000"));
        assertEquals(new BigDecimal("1422000.00"), valor.getMonto());
        assertEquals("COP", valor.getCodigoMoneda());
    }

    @Test
    void elRedondeoEsHalfUpADosDecimales() {
        assertEquals(new BigDecimal("10.01"), new PoliticaComisionBasica().calcular(cop("100.05")).getMonto());
        assertEquals(new BigDecimal("15.01"), new PoliticaComisionPremium().calcular(cop("100.05")).getMonto());
        assertEquals(new BigDecimal("0.02"), new PoliticaComisionBasica().calcular(cop("0.15")).getMonto());
        assertEquals(new BigDecimal("0.01"), new PoliticaComisionBasica().calcular(cop("0.14")).getMonto());
    }
}