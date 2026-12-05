package co.edu.udistrital.chibchaweb.mod04.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class OrdenCobroTest {

    private final Cliente pagador = Mockito.mock(Cliente.class);
    private final SitioWeb sitio = Mockito.mock(SitioWeb.class);

    private LineaCobro linea(String valor) {
        return new LineaCobro(sitio, new Periodo(new Fecha(2026, 1, 1), new Fecha(2026, 3, 31)),
                new Dinero(new BigDecimal(valor), "COP"), "Chibcha-Oro trimestral");
    }

    private OrdenCobro orden() {
        return new OrdenCobro("OC-2026-000001", pagador, new Fecha(2026, 4, 1), new Fecha(2026, 4, 15), linea("100000.10"));
    }

    private Pago pago(OrdenCobro orden, String referencia) {
        return new Pago(orden.calcularTotal(), "VISA **** 1234", referencia, FechaHora.ahora());
    }

    @Test
    void laOrdenNacePendienteConSuPrimeraLinea() {
        OrdenCobro orden = orden();
        assertTrue(orden.estaPendiente());
        assertEquals(1, orden.getLineas().size());
    }

    @Test
    void elTotalEsLaSumaExactaDeLasLineas() {
        OrdenCobro orden = orden();
        orden.agregarLinea(linea("0.20"));
        orden.agregarLinea(linea("50000.30"));
        assertEquals(new BigDecimal("150000.60"), orden.calcularTotal().getMonto());
    }

    @Test
    void laFechaLimiteDebeSerPosterior() {
        assertThrows(IllegalArgumentException.class, () -> new OrdenCobro("OC-2026-000001", pagador,
                new Fecha(2026, 4, 1), new Fecha(2026, 4, 1), linea("1")));
    }

    @Test
    void anularConPagoAprobadoFalla() {
        OrdenCobro orden = orden();
        orden.registrarIntento(pago(orden, "REF-1"));
        orden.registrarResultado("REF-1", EstadoPago.APROBADO, "AUT123", "00");
        assertThrows(IllegalStateException.class, orden::anular);
        assertEquals(EstadoOrdenCobro.PAGADA, orden.getEstado());
    }

    @Test
    void anularSinPagosAprobadosPasaAAnulada() {
        OrdenCobro orden = orden();
        orden.registrarIntento(pago(orden, "REF-1"));
        orden.registrarResultado("REF-1", EstadoPago.RECHAZADO, null, "51");
        orden.anular();
        assertEquals(EstadoOrdenCobro.ANULADA, orden.getEstado());
        assertThrows(IllegalStateException.class, () -> orden.agregarLinea(linea("1")));
    }

    @Test
    void elResultadoAprobadoPasaLaOrdenAPagada() {
        OrdenCobro orden = orden();
        orden.registrarIntento(pago(orden, "REF-1"));
        orden.registrarResultado("REF-1", EstadoPago.APROBADO, "AUT123", "00");
        assertEquals(EstadoOrdenCobro.PAGADA, orden.getEstado());
        assertFalse(orden.estaPendiente());
        assertTrue(orden.buscarPago("REF-1").estaAprobado());
    }

    @Test
    void elResultadoRechazadoDejaLaOrdenPendiente() {
        OrdenCobro orden = orden();
        orden.registrarIntento(pago(orden, "REF-1"));
        orden.registrarResultado("REF-1", EstadoPago.RECHAZADO, null, "51");
        assertTrue(orden.estaPendiente());
    }

    @Test
    void elIntentoDebeCoincidirConElTotalYNoRepetirReferencia() {
        OrdenCobro orden = orden();
        assertThrows(IllegalArgumentException.class, () -> orden.registrarIntento(
                new Pago(new Dinero(new BigDecimal("1"), "COP"), "VISA **** 1234", "REF-X", FechaHora.ahora())));
        orden.registrarIntento(pago(orden, "REF-1"));
        assertThrows(IllegalArgumentException.class, () -> orden.registrarIntento(pago(orden, "REF-1")));
        assertThrows(IllegalArgumentException.class,
                () -> orden.registrarResultado("NO-EXISTE", EstadoPago.APROBADO, "A", "00"));
    }

    @Test
    void elPagoSoloAceptaComprobanteSiEstaAprobado() {
        Pago pago = new Pago(new Dinero(new BigDecimal("10"), "COP"), "VISA **** 1234", "REF-1", FechaHora.ahora());
        assertEquals(EstadoPago.EN_VERIFICACION, pago.getEstado());
        assertThrows(IllegalStateException.class, () -> pago.asignarComprobante("CP-1"));
        pago.registrarResultado(EstadoPago.APROBADO, "AUT1", "00");
        pago.asignarComprobante("CP-1");
        assertEquals("CP-1", pago.getNumeroComprobante());
        assertThrows(IllegalStateException.class, () -> pago.registrarResultado(EstadoPago.RECHAZADO, null, "51"));
    }
}
