package co.edu.udistrital.chibchaweb.mod06.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class LiquidacionComisionTest {

    private final Distribuidor distribuidor = Mockito.mock(Distribuidor.class);
    private final Empleado aprobador = Mockito.mock(Empleado.class);

    private LiquidacionComision liquidacion() {
        return new LiquidacionComision("LQ-2026-0041", distribuidor,
                new Periodo(new Fecha(2026, 9, 1), new Fecha(2026, 9, 30)), 134,
                new Dinero(new BigDecimal("9480000"), "COP"), new Fecha(2026, 10, 1));
    }

    private LiquidacionComision aprobada() {
        LiquidacionComision liquidacion = liquidacion();
        liquidacion.calcular(new PoliticaComisionPremium());
        liquidacion.aprobar(aprobador, new Fecha(2026, 10, 5));
        return liquidacion;
    }

    private Cheque cheque(String valor) {
        return new Cheque("CH-001208", "TecnoRed S.A.S.", new Dinero(new BigDecimal(valor), "COP"), new Fecha(2026, 10, 6));
    }

    @Test
    void recorreElCicloCompleto() {
        LiquidacionComision liquidacion = liquidacion();
        assertEquals(EstadoLiquidacion.CONTABILIZADA, liquidacion.getEstado());
        assertNull(liquidacion.getValorComision());

        liquidacion.calcular(new PoliticaComisionPremium());
        assertEquals(EstadoLiquidacion.CALCULADA, liquidacion.getEstado());
        assertEquals(CategoriaDistribuidor.PREMIUM, liquidacion.getCategoriaAplicada());
        assertEquals(0, new BigDecimal("0.15").compareTo(liquidacion.getTasaAplicada()));
        assertEquals(new BigDecimal("1422000.00"), liquidacion.getValorComision().getMonto());

        liquidacion.aprobar(aprobador, new Fecha(2026, 10, 5));
        assertEquals(EstadoLiquidacion.APROBADA, liquidacion.getEstado());
        assertTrue(liquidacion.puedeGirarse());

        Cheque cheque = cheque("1422000");
        liquidacion.asignarCheque(cheque);
        assertEquals(EstadoLiquidacion.GIRADA, liquidacion.getEstado());
        assertFalse(liquidacion.puedeGirarse());
        assertEquals(liquidacion, cheque.getLiquidacion());
    }

    private static void assertNull(Object valor) {
        org.junit.jupiter.api.Assertions.assertNull(valor);
    }

    @Test
    void lasTransicionesInvalidasFallan() {
        LiquidacionComision nueva = liquidacion();
        assertThrows(IllegalStateException.class, () -> nueva.aprobar(aprobador, new Fecha(2026, 10, 5)));
        assertThrows(IllegalStateException.class, () -> nueva.asignarCheque(cheque("1422000")));
        assertFalse(nueva.puedeGirarse());

        LiquidacionComision calculada = liquidacion();
        calculada.calcular(new PoliticaComisionBasica());
        assertThrows(IllegalStateException.class, () -> calculada.calcular(new PoliticaComisionBasica()));
        assertThrows(IllegalStateException.class, () -> calculada.asignarCheque(cheque("948000")));

        LiquidacionComision girada = aprobada();
        girada.asignarCheque(cheque("1422000"));
        assertThrows(IllegalStateException.class, () -> girada.asignarCheque(cheque("1422000")));
        assertThrows(IllegalStateException.class, () -> girada.aprobar(aprobador, new Fecha(2026, 10, 6)));
    }

    @Test
    void elChequeDebeTenerElValorDeLaComision() {
        LiquidacionComision liquidacion = aprobada();
        Cheque equivocado = cheque("1000");
        assertThrows(IllegalArgumentException.class, () -> liquidacion.asignarCheque(equivocado));
        assertEquals(EstadoLiquidacion.APROBADA, liquidacion.getEstado());
        assertTrue(liquidacion.puedeGirarse());
        assertNull(liquidacion.getCheque());
        assertNull(equivocado.getLiquidacion());
    }

    @Test
    void unaComisionEnCeroNoSePuedeAprobar() {
        LiquidacionComision enCero = new LiquidacionComision("LQ-2026-0042", distribuidor,
                new Periodo(new Fecha(2026, 9, 1), new Fecha(2026, 9, 30)), 134,
                new Dinero(BigDecimal.ZERO, "COP"), new Fecha(2026, 10, 1));
        enCero.calcular(new PoliticaComisionBasica());

        assertThrows(IllegalStateException.class, () -> enCero.aprobar(aprobador, new Fecha(2026, 10, 5)));
        assertEquals(EstadoLiquidacion.CALCULADA, enCero.getEstado());
        assertNull(enCero.getAprobador());
    }

    @Test
    void anularSePermiteSalvoConChequeCobrado() {
        LiquidacionComision sinCheque = liquidacion();
        sinCheque.anular();
        assertEquals(EstadoLiquidacion.ANULADA, sinCheque.getEstado());
        assertThrows(IllegalStateException.class, sinCheque::anular);

        LiquidacionComision conCheque = aprobada();
        Cheque cheque = cheque("1422000");
        conCheque.asignarCheque(cheque);
        conCheque.anular();
        assertEquals(EstadoLiquidacion.ANULADA, conCheque.getEstado());
        assertEquals(EstadoCheque.ANULADO, cheque.getEstado());

        LiquidacionComision cobrada = aprobada();
        Cheque cobrado = cheque("1422000");
        cobrada.asignarCheque(cobrado);
        cobrado.cambiarEstado(EstadoCheque.ENVIADO, new Fecha(2026, 10, 8));
        cobrado.cambiarEstado(EstadoCheque.ENTREGADO, new Fecha(2026, 10, 9));
        cobrado.cambiarEstado(EstadoCheque.COBRADO, new Fecha(2026, 10, 12));
        assertThrows(IllegalStateException.class, cobrada::anular);
        assertEquals(EstadoLiquidacion.GIRADA, cobrada.getEstado());
    }

    @Test
    void validaElFormatoDelNumero() {
        assertThrows(IllegalArgumentException.class, () -> new LiquidacionComision("LQ-26-1", distribuidor,
                new Periodo(new Fecha(2026, 9, 1), new Fecha(2026, 9, 30)), 1,
                new Dinero(BigDecimal.ONE, "COP"), new Fecha(2026, 10, 1)));
    }
}