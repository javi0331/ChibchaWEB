package co.edu.udistrital.chibchaweb.mod06.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioEmpleado;
import co.edu.udistrital.chibchaweb.mod04.servicio.ServicioCobro;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.RepositorioLiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComisionBasica;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComisionPremium;
import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class ServicioComisionContabilizarTest {

    private static final Periodo OCTUBRE = new Periodo(new Fecha(2026, 10, 1), new Fecha(2026, 10, 31));

    private RepositorioLiquidacionComision repositorio;
    private ServicioDistribuidor servicioDistribuidor;
    private ServicioCobro servicioCobro;
    private ServicioComisionImpl servicio;
    private Distribuidor distribuidor;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioLiquidacionComision.class);
        servicioDistribuidor = mock(ServicioDistribuidor.class);
        servicioCobro = mock(ServicioCobro.class);
        servicio = new ServicioComisionImpl(repositorio, servicioDistribuidor, servicioCobro,
                mock(ServicioEmpleado.class), List.of(new PoliticaComisionBasica(), new PoliticaComisionPremium()),
                new TransactionTemplate(mock(PlatformTransactionManager.class)), false);
        distribuidor = mock(Distribuidor.class);
        when(distribuidor.getTotalDominiosActivos()).thenReturn(134);
        when(servicioDistribuidor.buscarPorId(3)).thenReturn(Optional.of(distribuidor));
        when(repositorio.existeParaPeriodo(3, OCTUBRE)).thenReturn(false);
        when(repositorio.siguienteNumero()).thenReturn("LQ-2026-0001");
        when(repositorio.guardar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void creaLaLiquidacionContabilizadaConLosDominiosYLaBaseDeLosPagosAprobados() {
        when(servicioCobro.calcularTotalFacturado(3, OCTUBRE))
                .thenReturn(new Dinero(new BigDecimal("5236000"), "COP"));

        LiquidacionComision liquidacion = servicio.contabilizarBase(3, OCTUBRE);

        assertEquals(EstadoLiquidacion.CONTABILIZADA, liquidacion.getEstado());
        assertEquals("LQ-2026-0001", liquidacion.getNumero());
        assertEquals(134, liquidacion.getNumeroDominios());
        assertEquals(new BigDecimal("5236000.00"), liquidacion.getBaseComision().getMonto());
        assertEquals(new Fecha(2026, 10, 1), liquidacion.getPeriodo().getInicio());
        assertEquals(new Fecha(2026, 10, 31), liquidacion.getPeriodo().getFin());
        assertEquals(distribuidor, liquidacion.getDistribuidor());
        assertNull(liquidacion.getValorComision());
        verify(repositorio).guardar(liquidacion);
    }

    @Test
    void unDistribuidorNoTieneDosLiquidacionesDelMismoPeriodo() {
        when(repositorio.existeParaPeriodo(3, OCTUBRE)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> servicio.contabilizarBase(3, OCTUBRE));

        verify(repositorio, never()).guardar(any());
        verify(servicioCobro, never()).calcularTotalFacturado(any(), any());
    }

    @Test
    void rechazaDistribuidorInexistenteYArgumentosNulos() {
        assertThrows(NoSuchElementException.class, () -> servicio.contabilizarBase(99, OCTUBRE));
        assertThrows(IllegalArgumentException.class, () -> servicio.contabilizarBase(null, OCTUBRE));
        assertThrows(IllegalArgumentException.class, () -> servicio.contabilizarBase(3, null));
        verify(repositorio, never()).guardar(any());
    }
}
