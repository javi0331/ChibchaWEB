package co.edu.udistrital.chibchaweb.mod06.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioEmpleado;
import co.edu.udistrital.chibchaweb.mod04.servicio.ServicioCobro;
import co.edu.udistrital.chibchaweb.mod06.dominio.Cheque;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoCheque;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComisionBasica;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComisionPremium;
import co.edu.udistrital.chibchaweb.mod06.dominio.RepositorioLiquidacionComision;
import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class ServicioComisionChequeTest {

    private RepositorioLiquidacionComision repositorio;
    private ServicioComisionImpl servicio;
    private Distribuidor distribuidor;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioLiquidacionComision.class);
        servicio = new ServicioComisionImpl(repositorio, mock(ServicioDistribuidor.class), mock(ServicioCobro.class),
                mock(ServicioEmpleado.class), List.of(new PoliticaComisionBasica(), new PoliticaComisionPremium()),
                new TransactionTemplate(mock(PlatformTransactionManager.class)), false);
        distribuidor = mock(Distribuidor.class);
        when(distribuidor.getBeneficiarioCheque()).thenReturn("TecnoRed S.A.S.");
        when(repositorio.siguienteConsecutivoCheque()).thenReturn("CH-000042");
        when(repositorio.actualizar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    private LiquidacionComision liquidacion(String numero, String base, boolean premium, boolean aprobada) {
        LiquidacionComision liquidacion = new LiquidacionComision(numero, distribuidor,
                new Periodo(new Fecha(2026, 9, 1), new Fecha(2026, 9, 30)), 134,
                new Dinero(new BigDecimal(base), "COP"), new Fecha(2026, 10, 1));
        liquidacion.calcular(premium ? new PoliticaComisionPremium() : new PoliticaComisionBasica());
        if (aprobada) {
            liquidacion.aprobar(mock(Empleado.class), new Fecha(2026, 10, 2));
        }
        return liquidacion;
    }

    @Test
    void giraElChequePremiumConElValorExactoYElValorEnLetras() {
        LiquidacionComision liquidacion = liquidacion("LQ-2026-0001", "9480000", true, true);
        when(repositorio.buscarPorIdParaActualizar(1)).thenReturn(Optional.of(liquidacion));

        Cheque cheque = servicio.generarCheque(1);

        assertEquals("CH-000042", cheque.getConsecutivo());
        assertEquals("TecnoRed S.A.S.", cheque.getBeneficiario());
        assertEquals(new BigDecimal("1422000.00"), cheque.getValor().getMonto());
        assertEquals("UN MILLÓN CUATROCIENTOS VEINTIDÓS MIL PESOS M/CTE", cheque.getValorEnLetras());
        assertEquals(FechaHora.ahora().getFecha(), cheque.getFechaGiro());
        assertEquals(EstadoCheque.GIRADO, cheque.getEstado());
        assertSame(liquidacion, cheque.getLiquidacion());
        assertEquals(EstadoLiquidacion.GIRADA, liquidacion.getEstado());
        assertSame(cheque, liquidacion.getCheque());
        assertTrue(cheque.valoresCoinciden());
        verify(repositorio).actualizar(liquidacion);
    }

    @Test
    void giraElChequeBasicoConElValorExacto() {
        LiquidacionComision liquidacion = liquidacion("LQ-2026-0002", "5236000", false, true);
        when(repositorio.buscarPorIdParaActualizar(2)).thenReturn(Optional.of(liquidacion));

        Cheque cheque = servicio.generarCheque(2);

        assertEquals(new BigDecimal("523600.00"), cheque.getValor().getMonto());
        assertEquals("QUINIENTOS VEINTITRÉS MIL SEISCIENTOS PESOS M/CTE", cheque.getValorEnLetras());
    }

    @Test
    void soloSeGiraUnaLiquidacionAprobadaYSinCheque() {
        LiquidacionComision calculada = liquidacion("LQ-2026-0003", "1000000", false, false);
        LiquidacionComision girada = liquidacion("LQ-2026-0004", "1000000", false, true);
        girada.asignarCheque(new Cheque("CH-000001", "TecnoRed S.A.S.", new Dinero(new BigDecimal("100000"), "COP"),
                new Fecha(2026, 10, 3)));
        when(repositorio.buscarPorIdParaActualizar(3)).thenReturn(Optional.of(calculada));
        when(repositorio.buscarPorIdParaActualizar(4)).thenReturn(Optional.of(girada));

        assertThrows(IllegalStateException.class, () -> servicio.generarCheque(3));
        assertThrows(IllegalStateException.class, () -> servicio.generarCheque(4));
        assertEquals(EstadoLiquidacion.CALCULADA, calculada.getEstado());
        verify(repositorio, never()).actualizar(any());
    }

    @Test
    void unaComisionEnCeroNoLlegaAAprobarseNiAGirarse() {
        LiquidacionComision liquidacion = liquidacion("LQ-2026-0005", "0", false, false);
        when(repositorio.buscarPorIdParaActualizar(5)).thenReturn(Optional.of(liquidacion));

        assertThrows(IllegalStateException.class, () -> liquidacion.aprobar(mock(Empleado.class), new Fecha(2026, 10, 2)));
        assertThrows(IllegalStateException.class, () -> servicio.generarCheque(5));
        assertEquals(EstadoLiquidacion.CALCULADA, liquidacion.getEstado());
        verify(repositorio, never()).actualizar(any());
    }

    @Test
    void rechazaLiquidacionInexistenteONula() {
        when(repositorio.buscarPorIdParaActualizar(99)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> servicio.generarCheque(99));
        assertThrows(IllegalArgumentException.class, () -> servicio.generarCheque(null));
    }

    @Test
    void listaSoloLasAprobadasSinCheque() {
        LiquidacionComision pendiente = liquidacion("LQ-2026-0006", "1000000", false, true);
        LiquidacionComision conCheque = liquidacion("LQ-2026-0007", "1000000", false, true);
        conCheque.asignarCheque(new Cheque("CH-000002", "TecnoRed S.A.S.", new Dinero(new BigDecimal("100000"), "COP"),
                new Fecha(2026, 10, 3)));
        when(repositorio.buscarPorEstado(EstadoLiquidacion.APROBADA)).thenReturn(List.of(pendiente, conCheque));

        assertEquals(List.of(pendiente), servicio.listarAprobadasSinCheque());
    }
}
