package co.edu.udistrital.chibchaweb.mod06.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioEmpleado;
import co.edu.udistrital.chibchaweb.mod04.servicio.ServicioCobro;
import co.edu.udistrital.chibchaweb.mod06.dominio.EstadoLiquidacion;
import co.edu.udistrital.chibchaweb.mod06.dominio.LiquidacionComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComision;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComisionBasica;
import co.edu.udistrital.chibchaweb.mod06.dominio.PoliticaComisionPremium;
import co.edu.udistrital.chibchaweb.mod06.dominio.RepositorioLiquidacionComision;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class ServicioComisionCalculoTest {

    private static final Periodo OCTUBRE = new Periodo(new Fecha(2026, 10, 1), new Fecha(2026, 10, 31));

    private RepositorioLiquidacionComision repositorio;
    private ServicioDistribuidor servicioDistribuidor;
    private ServicioCobro servicioCobro;
    private ServicioComisionImpl servicio;
    private List<LiquidacionComision> guardadas;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioLiquidacionComision.class);
        servicioDistribuidor = mock(ServicioDistribuidor.class);
        servicioCobro = mock(ServicioCobro.class);
        servicio = nuevo(true, List.of(new PoliticaComisionBasica(), new PoliticaComisionPremium()));
        guardadas = new ArrayList<>();
        when(repositorio.siguienteNumero()).thenReturn("LQ-2026-0001");
        when(repositorio.existeParaPeriodo(any(), any())).thenReturn(false);
        when(repositorio.guardar(any())).thenAnswer(invocacion -> {
            guardadas.add(invocacion.getArgument(0));
            return invocacion.getArgument(0);
        });
    }

    private ServicioComisionImpl nuevo(boolean programacionActiva, List<PoliticaComision> politicas) {
        return new ServicioComisionImpl(repositorio, servicioDistribuidor, servicioCobro, mock(ServicioEmpleado.class), politicas,
                new TransactionTemplate(mock(PlatformTransactionManager.class)), programacionActiva);
    }

    private Distribuidor distribuidor(int id, CategoriaDistribuidor categoria, String base) {
        Distribuidor distribuidor = mock(Distribuidor.class);
        when(distribuidor.getId()).thenReturn(id);
        when(distribuidor.getCategoria()).thenReturn(categoria);
        when(distribuidor.getTotalDominiosActivos()).thenReturn(categoria == CategoriaDistribuidor.PREMIUM ? 120 : 40);
        when(servicioDistribuidor.buscarPorId(id)).thenReturn(Optional.of(distribuidor));
        when(servicioCobro.calcularTotalFacturado(eq(id), any()))
                .thenReturn(new Dinero(new BigDecimal(base), "COP"));
        return distribuidor;
    }

    private void activos(Distribuidor... distribuidores) {
        when(servicioDistribuidor.listarActivos()).thenReturn(List.of(distribuidores));
    }

    @Test
    void elBasicoCobraDiezPorCientoDeLaBase() {
        activos(distribuidor(1, CategoriaDistribuidor.BASICO, "5236000"));

        assertEquals(1, servicio.calcularComisiones(OCTUBRE));

        LiquidacionComision liquidacion = guardadas.get(0);
        assertEquals(EstadoLiquidacion.CALCULADA, liquidacion.getEstado());
        assertEquals(CategoriaDistribuidor.BASICO, liquidacion.getCategoriaAplicada());
        assertEquals(new BigDecimal("0.10"), liquidacion.getTasaAplicada());
        assertEquals(new BigDecimal("523600.00"), liquidacion.getValorComision().getMonto());
        verify(repositorio).actualizar(liquidacion);
    }

    @Test
    void elPremiumCobraQuincePorCientoDeLaBase() {
        activos(distribuidor(2, CategoriaDistribuidor.PREMIUM, "9480000"));

        assertEquals(1, servicio.calcularComisiones(OCTUBRE));

        LiquidacionComision liquidacion = guardadas.get(0);
        assertEquals(CategoriaDistribuidor.PREMIUM, liquidacion.getCategoriaAplicada());
        assertEquals(new BigDecimal("0.15"), liquidacion.getTasaAplicada());
        assertEquals(new BigDecimal("1422000.00"), liquidacion.getValorComision().getMonto());
    }

    @Test
    void redondeaALosDosDecimalesConMitadHaciaArriba() {
        activos(distribuidor(1, CategoriaDistribuidor.BASICO, "1000.05"),
                distribuidor(2, CategoriaDistribuidor.PREMIUM, "333.33"));

        assertEquals(2, servicio.calcularComisiones(OCTUBRE));

        assertEquals(new BigDecimal("100.01"), guardadas.get(0).getValorComision().getMonto());
        assertEquals(new BigDecimal("50.00"), guardadas.get(1).getValorComision().getMonto());
    }

    @Test
    void unaBaseEnCeroNoGeneraLiquidacionNiSeCuenta() {
        activos(distribuidor(1, CategoriaDistribuidor.BASICO, "0"),
                distribuidor(2, CategoriaDistribuidor.BASICO, "0.00"),
                distribuidor(3, CategoriaDistribuidor.BASICO, "1000"));

        assertEquals(1, servicio.calcularComisiones(OCTUBRE));

        assertEquals(1, guardadas.size());
        assertEquals(3, guardadas.get(0).getDistribuidor().getId());
        verify(repositorio, never()).actualizar(org.mockito.ArgumentMatchers.argThat(
                l -> l.getDistribuidor().getId() != 3));
    }

    @Test
    void omiteAlosDistribuidoresQueYaTienenLiquidacionDelPeriodo() {
        activos(distribuidor(1, CategoriaDistribuidor.BASICO, "1000000"),
                distribuidor(2, CategoriaDistribuidor.BASICO, "2000000"));
        when(repositorio.existeParaPeriodo(1, OCTUBRE)).thenReturn(true);

        assertEquals(1, servicio.calcularComisiones(OCTUBRE));

        assertEquals(1, guardadas.size());
        assertEquals(2, guardadas.get(0).getDistribuidor().getId());
        verify(servicioCobro, never()).calcularTotalFacturado(eq(1), any());
    }

    @Test
    void elFalloDeUnDistribuidorNoDetieneElLote() {
        activos(distribuidor(1, CategoriaDistribuidor.BASICO, "1000000"),
                distribuidor(2, CategoriaDistribuidor.BASICO, "2000000"),
                distribuidor(3, CategoriaDistribuidor.PREMIUM, "3000000"));
        when(servicioCobro.calcularTotalFacturado(eq(2), any())).thenThrow(new IllegalStateException("falla simulada"));

        assertEquals(2, servicio.calcularComisiones(OCTUBRE));

        assertEquals(List.of(1, 3), guardadas.stream().map(l -> l.getDistribuidor().getId()).toList());
    }

    @Test
    void sinPoliticaParaLaCategoriaElDistribuidorNoQuedaCalculado() {
        servicio = nuevo(true, List.of(new PoliticaComisionBasica()));
        activos(distribuidor(1, CategoriaDistribuidor.PREMIUM, "1000000"),
                distribuidor(2, CategoriaDistribuidor.BASICO, "1000000"));

        assertEquals(1, servicio.calcularComisiones(OCTUBRE));

        verify(repositorio, never()).actualizar(guardadas.get(0));
        assertEquals(EstadoLiquidacion.CONTABILIZADA, guardadas.get(0).getEstado());
        assertEquals(EstadoLiquidacion.CALCULADA, guardadas.get(1).getEstado());
        verify(repositorio).actualizar(guardadas.get(1));
    }

    @Test
    void unaCategoriaNuevaEsOtraEstrategiaSinTocarElServicio() {
        PoliticaComision especial = new PoliticaComision() {
            @Override
            public CategoriaDistribuidor obtenerCategoria() {
                return CategoriaDistribuidor.PREMIUM;
            }

            @Override
            public BigDecimal obtenerTasa() {
                return new BigDecimal("0.20");
            }

            @Override
            public Dinero calcular(Dinero base) {
                return base.multiplicar(obtenerTasa());
            }
        };
        servicio = nuevo(true, List.of(new PoliticaComisionBasica(), especial));
        activos(distribuidor(2, CategoriaDistribuidor.PREMIUM, "1000000"));

        servicio.calcularComisiones(OCTUBRE);

        assertEquals(new BigDecimal("200000.00"), guardadas.get(0).getValorComision().getMonto());
    }

    @Test
    void sinDistribuidoresActivosDevuelveCero() {
        activos();
        assertEquals(0, servicio.calcularComisiones(OCTUBRE));
    }

    @Test
    void elPeriodoEsObligatorioYLasPoliticasNoSeRepitenPorCategoria() {
        assertThrows(IllegalArgumentException.class, () -> servicio.calcularComisiones(null));
        assertThrows(IllegalArgumentException.class, () -> nuevo(true, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> nuevo(true, List.of(new PoliticaComisionBasica(), new PoliticaComisionBasica())));
    }

    @Test
    void elPeriodoProgramadoEsElMesAnteriorCompleto() {
        Periodo enero = ServicioComisionImpl.mesAnterior(new Fecha(2026, 1, 15));
        assertEquals(new Fecha(2025, 12, 1), enero.getInicio());
        assertEquals(new Fecha(2025, 12, 31), enero.getFin());
        Periodo marzo = ServicioComisionImpl.mesAnterior(new Fecha(2026, 3, 1));
        assertEquals(new Fecha(2026, 2, 1), marzo.getInicio());
        assertEquals(new Fecha(2026, 2, 28), marzo.getFin());
        Periodo bisiesto = ServicioComisionImpl.mesAnterior(new Fecha(2024, 3, 31));
        assertEquals(new Fecha(2024, 2, 29), bisiesto.getFin());
    }

    @Test
    void laTareaProgramadaSoloCalculaSiLaProgramacionEstaActiva() {
        activos();
        nuevo(false, List.of(new PoliticaComisionBasica())).ejecutarCalculoProgramado();
        verify(servicioDistribuidor, never()).listarActivos();

        servicio.ejecutarCalculoProgramado();
        verify(servicioDistribuidor).listarActivos();
    }

    @Test
    void consultaLasLiquidacionesPorDistribuidorYEstado() {
        LiquidacionComision contabilizada = mock(LiquidacionComision.class);
        when(contabilizada.getId()).thenReturn(1);
        when(contabilizada.getEstado()).thenReturn(EstadoLiquidacion.CONTABILIZADA);
        LiquidacionComision calculada = mock(LiquidacionComision.class);
        when(calculada.getId()).thenReturn(2);
        when(calculada.getEstado()).thenReturn(EstadoLiquidacion.CALCULADA);
        when(repositorio.buscarPorDistribuidor(5)).thenReturn(List.of(contabilizada, calculada));
        when(repositorio.buscarPorEstado(EstadoLiquidacion.CALCULADA)).thenReturn(List.of(calculada));
        when(repositorio.buscarPorEstado(EstadoLiquidacion.CONTABILIZADA)).thenReturn(List.of(contabilizada));
        when(repositorio.buscarPorEstado(EstadoLiquidacion.APROBADA)).thenReturn(List.of());
        when(repositorio.buscarPorEstado(EstadoLiquidacion.GIRADA)).thenReturn(List.of());
        when(repositorio.buscarPorEstado(EstadoLiquidacion.ANULADA)).thenReturn(List.of());

        assertEquals(List.of(calculada, contabilizada), servicio.consultarLiquidaciones(5, null));
        assertEquals(List.of(calculada), servicio.consultarLiquidaciones(5, EstadoLiquidacion.CALCULADA));
        assertEquals(List.of(calculada), servicio.consultarLiquidaciones(null, EstadoLiquidacion.CALCULADA));
        assertEquals(List.of(calculada, contabilizada), servicio.consultarLiquidaciones(null, null));
    }
}
