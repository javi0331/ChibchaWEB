package co.edu.udistrital.chibchaweb.mod06.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

class ServicioComisionAprobacionTest {

    private RepositorioLiquidacionComision repositorio;
    private ServicioEmpleado servicioEmpleado;
    private ServicioComisionImpl servicio;
    private Empleado empleado;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioLiquidacionComision.class);
        servicioEmpleado = mock(ServicioEmpleado.class);
        servicio = new ServicioComisionImpl(repositorio, mock(ServicioDistribuidor.class), mock(ServicioCobro.class),
                servicioEmpleado, List.of(new PoliticaComisionBasica(), new PoliticaComisionPremium()),
                new TransactionTemplate(mock(PlatformTransactionManager.class)), false);
        empleado = mock(Empleado.class);
        when(empleado.estaActivo()).thenReturn(true);
        when(servicioEmpleado.buscarPorId(7)).thenReturn(Optional.of(empleado));
        when(repositorio.actualizar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    private LiquidacionComision calculada() {
        LiquidacionComision liquidacion = new LiquidacionComision("LQ-2026-0041", mock(Distribuidor.class),
                new Periodo(new Fecha(2026, 9, 1), new Fecha(2026, 9, 30)), 134,
                new Dinero(new BigDecimal("9480000"), "COP"), new Fecha(2026, 10, 1));
        liquidacion.calcular(new PoliticaComisionPremium());
        return liquidacion;
    }

    @Test
    void aprobarUnaCalculadaLaPasaAAprobadaConElAprobadorYLaFecha() {
        LiquidacionComision liquidacion = calculada();
        when(repositorio.buscarPorIdParaActualizar(5)).thenReturn(Optional.of(liquidacion));

        LiquidacionComision resultado = servicio.aprobarLiquidacion(5, 7);

        assertSame(liquidacion, resultado);
        assertEquals(EstadoLiquidacion.APROBADA, resultado.getEstado());
        assertSame(empleado, resultado.getAprobador());
        assertEquals(FechaHora.ahora().getFecha(), resultado.getFechaAprobacion());
        verify(repositorio).actualizar(liquidacion);
    }

    @Test
    void soloLaCalculadaSePuedeAprobar() {
        LiquidacionComision liquidacion = calculada();
        liquidacion.aprobar(empleado, new Fecha(2026, 10, 2));
        when(repositorio.buscarPorIdParaActualizar(5)).thenReturn(Optional.of(liquidacion));
        LiquidacionComision contabilizada = new LiquidacionComision("LQ-2026-0042", mock(Distribuidor.class),
                new Periodo(new Fecha(2026, 9, 1), new Fecha(2026, 9, 30)), 1,
                new Dinero(new BigDecimal("1000"), "COP"), new Fecha(2026, 10, 1));
        when(repositorio.buscarPorIdParaActualizar(6)).thenReturn(Optional.of(contabilizada));

        assertThrows(IllegalStateException.class, () -> servicio.aprobarLiquidacion(5, 7));
        assertThrows(IllegalStateException.class, () -> servicio.aprobarLiquidacion(6, 7));
        assertEquals(EstadoLiquidacion.CONTABILIZADA, contabilizada.getEstado());
        verify(repositorio, never()).actualizar(any());
    }

    @Test
    void rechazaLiquidacionOEmpleadoInexistentesNulosOInactivos() {
        LiquidacionComision liquidacion = calculada();
        when(repositorio.buscarPorIdParaActualizar(5)).thenReturn(Optional.of(liquidacion));
        when(repositorio.buscarPorIdParaActualizar(99)).thenReturn(Optional.empty());
        Empleado inactivo = mock(Empleado.class);
        when(inactivo.estaActivo()).thenReturn(false);
        when(servicioEmpleado.buscarPorId(8)).thenReturn(Optional.of(inactivo));
        when(servicioEmpleado.buscarPorId(404)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> servicio.aprobarLiquidacion(99, 7));
        assertThrows(NoSuchElementException.class, () -> servicio.aprobarLiquidacion(5, 404));
        assertThrows(IllegalStateException.class, () -> servicio.aprobarLiquidacion(5, 8));
        assertThrows(IllegalArgumentException.class, () -> servicio.aprobarLiquidacion(null, 7));
        assertThrows(IllegalArgumentException.class, () -> servicio.aprobarLiquidacion(5, null));
        assertEquals(EstadoLiquidacion.CALCULADA, liquidacion.getEstado());
        assertNull(liquidacion.getAprobador());
    }

    @Test
    void listarCalculadasConsultaSoloEseEstado() {
        LiquidacionComision liquidacion = calculada();
        when(repositorio.buscarPorEstado(EstadoLiquidacion.CALCULADA)).thenReturn(List.of(liquidacion));

        assertEquals(List.of(liquidacion), servicio.listarCalculadas());
    }
}
