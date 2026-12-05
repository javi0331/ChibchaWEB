package co.edu.udistrital.chibchaweb.mod04.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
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

class ServicioCobroHistoricoTest {

    private RepositorioOrdenCobro repositorio;
    private ServicioCobroImpl servicio;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioOrdenCobro.class);
        servicio = new ServicioCobroImpl(repositorio, mock(ServicioSitioWeb.class), mock(ServicioDistribuidor.class),
                mock(PasarelaPago.class), new TransactionTemplate(mock(PlatformTransactionManager.class)), 15, true);
    }

    private static Pago pago(String referencia, Fecha fecha, int hora) {
        return new Pago(new Dinero(new BigDecimal("100000.00"), "COP"), "VISA **** 1111", referencia,
                new FechaHora(fecha, hora, 0, 0));
    }

    private void ordenesDe(int idContratante, Pago... pagos) {
        OrdenCobro orden = mock(OrdenCobro.class);
        when(orden.getPagos()).thenReturn(List.of(pagos));
        when(repositorio.buscarPorPagador(org.mockito.ArgumentMatchers.eq(idContratante), any()))
                .thenReturn(List.of(orden));
    }

    @Test
    void incluyeLosLimitesDelPeriodoYExcluyeLoDeFuera() {
        ordenesDe(5,
                pago("REF-ANTES", new Fecha(2026, 9, 30), 23),
                pago("REF-INICIO", new Fecha(2026, 10, 1), 0),
                pago("REF-MEDIO", new Fecha(2026, 10, 15), 12),
                pago("REF-FIN", new Fecha(2026, 10, 31), 23),
                pago("REF-DESPUES", new Fecha(2026, 11, 1), 0));
        List<Pago> historico = servicio.consultarHistorico(5,
                new Periodo(new Fecha(2026, 10, 1), new Fecha(2026, 10, 31)));
        assertEquals(List.of("REF-FIN", "REF-MEDIO", "REF-INICIO"),
                historico.stream().map(Pago::getReferenciaTransaccion).toList());
    }

    @Test
    void sinPeriodoDevuelveTodosLosPagosDelMasRecienteAlMasAntiguo() {
        ordenesDe(5,
                pago("REF-A", new Fecha(2026, 1, 1), 8),
                pago("REF-B", new Fecha(2026, 12, 1), 8),
                pago("REF-C", new Fecha(2026, 6, 1), 8));
        assertEquals(List.of("REF-B", "REF-C", "REF-A"), servicio.consultarHistorico(5, null).stream()
                .map(Pago::getReferenciaTransaccion).toList());
    }

    @Test
    void sinOrdenesDevuelveListaVaciaYElContratanteEsObligatorio() {
        when(repositorio.buscarPorPagador(org.mockito.ArgumentMatchers.eq(9), any())).thenReturn(List.of());
        assertTrue(servicio.consultarHistorico(9, null).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> servicio.consultarHistorico(null, null));
    }
}
