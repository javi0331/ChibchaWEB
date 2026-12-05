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