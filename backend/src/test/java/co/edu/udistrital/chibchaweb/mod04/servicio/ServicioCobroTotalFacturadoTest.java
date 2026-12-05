package co.edu.udistrital.chibchaweb.mod04.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.integracion.PasarelaPago;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class ServicioCobroTotalFacturadoTest {

    private static final Periodo OCTUBRE = new Periodo(new Fecha(2026, 10, 1), new Fecha(2026, 10, 31));

    private RepositorioOrdenCobro repositorio;
    private ServicioCobroImpl servicio;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioOrdenCobro.class);
        servicio = new ServicioCobroImpl(repositorio, mock(ServicioSitioWeb.class), mock(ServicioDistribuidor.class),
                mock(PasarelaPago.class), new TransactionTemplate(mock(PlatformTransactionManager.class)), 15, true);
    }

    private static Pago pago(String referencia, String monto, Fecha fecha, EstadoPago estado) {
        Pago pago = new Pago(new Dinero(new BigDecimal(monto), "COP"), "VISA **** 1111", referencia,
                new FechaHora(fecha, 10, 0, 0));
        if (estado != EstadoPago.EN_VERIFICACION) {
            pago.registrarResultado(estado, estado == EstadoPago.APROBADO ? "AUT123" : null, "00");
        }
        return pago;
    }

    private void ordenesDe(int idContratante, Pago... pagos) {
        OrdenCobro orden = mock(OrdenCobro.class);
        when(orden.getPagos()).thenReturn(List.of(pagos));
        when(repositorio.buscarPorPagador(eq(idContratante), any())).thenReturn(List.of(orden));
    }

    @Test
    void sumaExactamenteSoloLosPagosAprobadosDentroDelPeriodoIncluidosLosLimites() {
        ordenesDe(7,
                pago("A", "1000000.10", new Fecha(2026, 10, 1), EstadoPago.APROBADO),
                pago("B", "2000000.20", new Fecha(2026, 10, 15), EstadoPago.APROBADO),
                pago("C", "0.05", new Fecha(2026, 10, 31), EstadoPago.APROBADO),
                pago("D", "999999.00", new Fecha(2026, 10, 10), EstadoPago.RECHAZADO),
                pago("E", "888888.00", new Fecha(2026, 10, 11), EstadoPago.EN_VERIFICACION),
                pago("F", "777777.00", new Fecha(2026, 9, 30), EstadoPago.APROBADO),
                pago("G", "666666.00", new Fecha(2026, 11, 1), EstadoPago.APROBADO));

        Dinero total = servicio.calcularTotalFacturado(7, OCTUBRE);

        assertEquals(new BigDecimal("3000000.35"), total.getMonto());
        assertEquals("COP", total.getCodigoMoneda());
    }

    @Test
    void sinPagosAprobadosElTotalEsCeroConEscalaDos() {
        ordenesDe(8, pago("A", "500.00", new Fecha(2026, 10, 3), EstadoPago.RECHAZADO));
        assertEquals(new BigDecimal("0.00"), servicio.calcularTotalFacturado(8, OCTUBRE).getMonto());
        when(repositorio.buscarPorPagador(eq(9), any())).thenReturn(List.of());
        assertEquals(new BigDecimal("0.00"), servicio.calcularTotalFacturado(9, OCTUBRE).getMonto());
    }

    @Test
    void elContratanteYElPeriodoSonObligatorios() {
        assertThrows(IllegalArgumentException.class, () -> servicio.calcularTotalFacturado(null, OCTUBRE));
        assertThrows(IllegalArgumentException.class, () -> servicio.calcularTotalFacturado(7, null));
    }
}
