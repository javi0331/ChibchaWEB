package co.edu.udistrital.chibchaweb.mod06.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ChequeTest {

    private Cheque cheque(String valor) {
        return new Cheque("CH-001208", "TecnoRed S.A.S.", new Dinero(new BigDecimal(valor), "COP"), new Fecha(2026, 10, 6));
    }

    @Test
    void naceGiradoYSusValoresCoinciden() {
        Cheque cheque = cheque("1422000");
        assertEquals(EstadoCheque.GIRADO, cheque.getEstado());
        assertTrue(cheque.valoresCoinciden());
        assertEquals("UN MILLÓN CUATROCIENTOS VEINTIDÓS MIL PESOS M/CTE", cheque.getValorEnLetras());
    }

    @Test
    void comparaElValorContraLaComisionDeLaLiquidacion() {
        LiquidacionComision liquidacion = new LiquidacionComision("LQ-2026-0041",
                org.mockito.Mockito.mock(co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor.class),
                new co.edu.udistrital.chibchaweb.mod01.dominio.Periodo(new Fecha(2026, 9, 1), new Fecha(2026, 9, 30)),
                134, new Dinero(new BigDecimal("9480000"), "COP"), new Fecha(2026, 10, 1));
        liquidacion.calcular(new PoliticaComisionPremium());
        Cheque igual = cheque("1422000.00");
        Cheque distinto = cheque("1422000.01");
        Cheque otraMoneda = new Cheque("CH-001209", "TecnoRed S.A.S.", new Dinero(new BigDecimal("1422000"), "USD"),
                new Fecha(2026, 10, 6));
        igual.asignarLiquidacion(liquidacion);
        distinto.asignarLiquidacion(liquidacion);
        otraMoneda.asignarLiquidacion(liquidacion);

        assertTrue(igual.valoresCoinciden());
        assertFalse(distinto.valoresCoinciden());
        assertFalse(otraMoneda.valoresCoinciden());
        assertFalse(igual.coincideConValor(null));
        assertTrue(cheque("10").valoresCoinciden());
    }

    @Test
    void rechazaValorNoPositivo() {
        assertThrows(IllegalArgumentException.class, () -> cheque("0"));
    }

    @Test
    void sigueElCicloDeEstados() {
        Cheque cheque = cheque("523600");
        assertFalse(cheque.puedeCambiarA(EstadoCheque.COBRADO));
        cheque.cambiarEstado(EstadoCheque.ENVIADO, new Fecha(2026, 10, 8));
        cheque.cambiarEstado(EstadoCheque.ENTREGADO, new Fecha(2026, 10, 9));
        cheque.cambiarEstado(EstadoCheque.COBRADO, new Fecha(2026, 10, 12));
        assertEquals(new Fecha(2026, 10, 12), cheque.getFechaEstado());
        assertFalse(cheque.puedeCambiarA(EstadoCheque.ANULADO));
        assertThrows(IllegalStateException.class, () -> cheque.cambiarEstado(EstadoCheque.ANULADO, new Fecha(2026, 10, 13)));
    }
}