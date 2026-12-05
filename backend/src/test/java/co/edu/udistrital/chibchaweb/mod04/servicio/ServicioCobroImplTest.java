package co.edu.udistrital.chibchaweb.mod04.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.Plataforma;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.LineaCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.integracion.PasarelaPago;
import co.edu.udistrital.chibchaweb.mod04.integracion.RespuestaPasarela;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class ServicioCobroImplTest {

    private static final Fecha HOY = new Fecha(2026, 12, 5);

    private RepositorioOrdenCobro repositorio;
    private ServicioSitioWeb servicioSitioWeb;
    private ServicioDistribuidor servicioDistribuidor;
    private PasarelaPago pasarela;
    private ServicioCobroImpl servicio;
    private List<OrdenCobro> guardadas;
    private List<SitioWeb> sitios;
    private PlanPago trimestral;
    private PlanPago anual;
    private PaqueteHosting oro;
    private int siguiente;
    private int siguienteIdSitio;

    private static TransactionTemplate plantilla() {
        return new TransactionTemplate(mock(PlatformTransactionManager.class));
    }

    @BeforeEach
    void preparar() {
        guardadas = new ArrayList<>();
        sitios = new ArrayList<>();
        siguiente = 1;
        siguienteIdSitio = 1;
        repositorio = mock(RepositorioOrdenCobro.class);
        servicioSitioWeb = mock(ServicioSitioWeb.class);
        servicioDistribuidor = mock(ServicioDistribuidor.class);
        pasarela = mock(PasarelaPago.class);
        servicio = new ServicioCobroImpl(repositorio, servicioSitioWeb, servicioDistribuidor, pasarela, plantilla(), 15, true);

        when(repositorio.siguienteNumero()).thenAnswer(i -> String.format("OC-2026-%06d", siguiente++));
        when(repositorio.guardar(any())).thenAnswer(i -> {
            OrdenCobro orden = i.getArgument(0);
            guardadas.add(orden);
            return orden;
        });
        when(repositorio.buscarPendientesPorPagador(anyInt())).thenAnswer(i -> guardadas.stream()
                .filter(o -> o.getPagador().getId().equals(i.getArgument(0)) && o.estaPendiente()).toList());
        when(servicioSitioWeb.listarPorCobrar(any())).thenAnswer(i -> sitios.stream()
                .filter(s -> s.estaPorCobrar(i.getArgument(0))).toList());
        org.mockito.Mockito.doAnswer(i -> {
            sitios.stream().filter(s -> s.getId().equals(i.getArgument(0))).findFirst().orElseThrow()
                    .avanzarFechaProximoCobro();
            return null;
        }).when(servicioSitioWeb).registrarCobroGenerado(anyInt());
        when(servicioDistribuidor.buscarPorCliente(anyInt())).thenReturn(Optional.empty());

        trimestral = new PlanPago("Trimestral", 3);
        anual = new PlanPago("Anual", 12);
        oro = new PaqueteHosting("Chibcha-Oro", "Hospedaje para pequenos negocios");
        oro.fijarTarifa(trimestral, new Dinero(new BigDecimal("139900"), "COP"), new Fecha(2026, 1, 1));
        oro.fijarTarifa(anual, new Dinero(new BigDecimal("499900.50"), "COP"), new Fecha(2026, 1, 1));
    }

    private Cliente cliente(int id) {
        Cliente cliente = mock(Cliente.class);
        when(cliente.getId()).thenReturn(id);
        return cliente;
    }

    private SitioWeb sitio(Cliente titular, String nombre, PlanPago plan, Fecha proximoCobro) {
        SitioWeb sitio = new SitioWeb(nombre, Plataforma.UNIX, oro, plan, proximoCobro);
        ReflectionTestUtils.setField(sitio, "id", siguienteIdSitio++);
        sitio.setTitular(titular);
        sitios.add(sitio);
        return sitio;
    }

    private Distribuidor distribuidor(int id, boolean activo, Cliente... cartera) {
        Distribuidor distribuidor = mock(Distribuidor.class);
        when(distribuidor.getId()).thenReturn(id);
        when(distribuidor.estaActivo()).thenReturn(activo);
        for (Cliente cliente : cartera) {
            when(servicioDistribuidor.buscarPorCliente(cliente.getId())).thenReturn(Optional.of(distribuidor));
        }
        return distribuidor;
    }

    private OrdenCobro ordenDe(int idPagador) {
        return guardadas.stream().filter(o -> o.getPagador().getId() == idPagador).findFirst().orElseThrow();
    }

    @Test
    void generaUnaOrdenPorSitioDirectoYUnaConsolidadaPorDistribuidor() {
        Cliente directoA = cliente(10);
        Cliente directoB = cliente(11);
        Cliente carteraC = cliente(20);
        Cliente carteraD = cliente(21);
        distribuidor(100, true, carteraC, carteraD);
        sitio(directoA, "tienda-a", trimestral, new Fecha(2026, 11, 1));
        sitio(directoA, "blog-a", anual, new Fecha(2026, 12, 5));
        sitio(directoB, "tienda-b", trimestral, new Fecha(2026, 10, 1));
        sitio(carteraC, "sitio-c1", trimestral, new Fecha(2026, 9, 1));
        sitio(carteraC, "sitio-c2", anual, new Fecha(2026, 9, 1));
        sitio(carteraD, "sitio-d1", trimestral, new Fecha(2026, 12, 5));
        sitio(carteraD, "futuro", trimestral, new Fecha(2027, 1, 1));

        Integer generadas = servicio.generarOrdenesDelCiclo(HOY);

        assertEquals(4, generadas);
        assertEquals(4, guardadas.size());
        assertEquals(2, guardadas.stream().filter(o -> o.getPagador().getId() == 10).count());
        assertEquals(1, ordenDe(11).getLineas().size());
        OrdenCobro consolidada = ordenDe(100);
        assertEquals(3, consolidada.getLineas().size());
        BigDecimal suma = consolidada.getLineas().stream().map(l -> l.getValor().getMonto())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("779700.50"), suma);
        assertEquals(suma, consolidada.calcularTotal().getMonto());
        assertEquals(EstadoOrdenCobro.PENDIENTE, consolidada.getEstado());
        assertEquals(guardadas.size(), guardadas.stream().map(OrdenCobro::getNumero).distinct().count());
        verify(servicioSitioWeb, times(6)).registrarCobroGenerado(anyInt());
    }

    @Test
    void laLineaCubreElPeriodoDelPlanYLaOrdenTienePlazo() {
        sitio(cliente(10), "tienda", trimestral, new Fecha(2026, 11, 1));
        sitio(cliente(11), "anual", anual, new Fecha(2026, 9, 1));

        servicio.generarOrdenesDelCiclo(HOY);

        LineaCobro trimestre = ordenDe(10).getLineas().get(0);
        assertEquals(new Fecha(2026, 11, 1), trimestre.getPeriodo().getInicio());
        assertEquals(new Fecha(2027, 1, 31), trimestre.getPeriodo().getFin());
        assertEquals(new BigDecimal("139900.00"), trimestre.getValor().getMonto());
        LineaCobro anio = ordenDe(11).getLineas().get(0);
        assertEquals(new Fecha(2026, 9, 1), anio.getPeriodo().getInicio());
        assertEquals(new Fecha(2027, 8, 31), anio.getPeriodo().getFin());
        assertEquals(HOY, ordenDe(10).getFechaGeneracion());
        assertEquals(new Fecha(2026, 12, 20), ordenDe(10).getFechaLimitePago());
    }

    @Test
    void repetirElMismoCicloNoDuplicaOrdenes() {
        Cliente directo = cliente(10);
        Cliente carteraC = cliente(20);
        distribuidor(100, true, carteraC);
        sitio(directo, "tienda", trimestral, new Fecha(2026, 11, 1));
        sitio(carteraC, "sitio-c", anual, new Fecha(2026, 9, 1));

        assertEquals(2, servicio.generarOrdenesDelCiclo(HOY));
        assertEquals(0, servicio.generarOrdenesDelCiclo(HOY));

        assertEquals(2, guardadas.size());
        verify(servicioSitioWeb, times(2)).registrarCobroGenerado(anyInt());
    }

    @Test
    void noGeneraSiYaHayOrdenPendienteDelMismoSitioYPeriodo() {
        Cliente directo = cliente(10);
        Cliente carteraC = cliente(20);
        distribuidor(100, true, carteraC);
        SitioWeb propio = sitio(directo, "tienda", trimestral, new Fecha(2026, 11, 1));
        SitioWeb deCartera = sitio(carteraC, "sitio-c", anual, new Fecha(2026, 9, 1));
        assertEquals(2, servicio.generarOrdenesDelCiclo(HOY));
        ReflectionTestUtils.setField(propio, "fechaProximoCobro", new Fecha(2026, 11, 1));
        ReflectionTestUtils.setField(deCartera, "fechaProximoCobro", new Fecha(2026, 9, 1));

        assertEquals(0, servicio.generarOrdenesDelCiclo(HOY));

        assertEquals(2, guardadas.size());
        verify(servicioSitioWeb, times(2)).registrarCobroGenerado(anyInt());
    }

    @Test
    void unaOrdenAnuladaPermiteGenerarDeNuevoElMismoPeriodo() {
        SitioWeb propio = sitio(cliente(10), "tienda", trimestral, new Fecha(2026, 11, 1));
        servicio.generarOrdenesDelCiclo(HOY);
        guardadas.get(0).anular();
        ReflectionTestUtils.setField(propio, "fechaProximoCobro", new Fecha(2026, 11, 1));

        assertEquals(1, servicio.generarOrdenesDelCiclo(HOY));

        assertEquals(2, guardadas.size());
    }

    @Test
    void siUnSitioDeCarteraYaEstaFacturadoLaConsolidadaSoloLlevaLosDemas() {
        Cliente carteraC = cliente(20);
        distribuidor(100, true, carteraC);
        SitioWeb facturado = sitio(carteraC, "ya-facturado", trimestral, new Fecha(2026, 11, 1));
        servicio.generarOrdenesDelCiclo(HOY);
        ReflectionTestUtils.setField(facturado, "fechaProximoCobro", new Fecha(2026, 11, 1));
        sitio(carteraC, "nuevo", trimestral, new Fecha(2026, 12, 1));

        assertEquals(1, servicio.generarOrdenesDelCiclo(HOY));

        assertEquals(2, guardadas.size());
        assertEquals(1, guardadas.get(1).getLineas().size());
        assertEquals("nuevo", guardadas.get(1).getLineas().get(0).getSitioWeb().getNombre());
    }

    @Test
    void losSitiosDeUnDistribuidorInactivoNoSeCobranNiAvanzan() {
        Cliente carteraC = cliente(20);
        distribuidor(100, false, carteraC);
        SitioWeb sitio = sitio(carteraC, "sitio-c", trimestral, new Fecha(2026, 11, 1));

        assertEquals(0, servicio.generarOrdenesDelCiclo(HOY));

        assertTrue(guardadas.isEmpty());
        assertEquals(new Fecha(2026, 11, 1), sitio.getFechaProximoCobro());
        verify(servicioSitioWeb, never()).registrarCobroGenerado(anyInt());
    }

    @Test
    void sinSitiosPorCobrarNoGeneraNada() {
        sitio(cliente(10), "futuro", trimestral, new Fecha(2027, 3, 1));
        assertEquals(0, servicio.generarOrdenesDelCiclo(HOY));
        assertTrue(guardadas.isEmpty());
    }

    @Test
    void laFechaDelCicloEsObligatoria() {
        assertThrows(IllegalArgumentException.class, () -> servicio.generarOrdenesDelCiclo(null));
    }

    @Test
    void laTareaProgramadaGeneraSoloSiLaProgramacionEstaActiva() {
        ServicioCobroImpl apagado = new ServicioCobroImpl(repositorio, servicioSitioWeb, servicioDistribuidor, pasarela, plantilla(), 15, false);
        apagado.ejecutarCicloProgramado();
        verify(servicioSitioWeb, never()).listarPorCobrar(any());
        servicio.ejecutarCicloProgramado();
        verify(servicioSitioWeb, times(1)).listarPorCobrar(any());
    }

    @Test
    void unSegundoCicloSimultaneoSeRechazaYElProgramadoSeOmite() throws Exception {
        sitio(cliente(10), "tienda", trimestral, new Fecha(2026, 11, 1));
        CountDownLatch dentro = new CountDownLatch(1);
        CountDownLatch liberar = new CountDownLatch(1);
        org.mockito.Mockito.doAnswer(i -> {
            dentro.countDown();
            liberar.await(10, TimeUnit.SECONDS);
            return List.of();
        }).when(servicioSitioWeb).listarPorCobrar(any());
        AtomicReference<Throwable> fallo = new AtomicReference<>();
        Thread primero = new Thread(() -> {
            try {
                servicio.generarOrdenesDelCiclo(HOY);
            } catch (Throwable e) {
                fallo.set(e);
            }
        });
        primero.start();
        assertTrue(dentro.await(10, TimeUnit.SECONDS));

        IllegalStateException rechazo = assertThrows(IllegalStateException.class,
                () -> servicio.generarOrdenesDelCiclo(HOY));
        assertEquals("Ya hay un ciclo de cobro en curso.", rechazo.getMessage());
        servicio.ejecutarCicloProgramado();
        verify(servicioSitioWeb, times(1)).listarPorCobrar(any());

        liberar.countDown();
        primero.join(10000);
        assertNull(fallo.get());
        assertEquals(0, servicio.generarOrdenesDelCiclo(HOY));
    }


    @Test
    void elPlazoDePagoDebeSerPositivo() {
        assertThrows(IllegalArgumentException.class,
                () -> new ServicioCobroImpl(repositorio, servicioSitioWeb, servicioDistribuidor, pasarela, plantilla(), 0, true));
    }

    private OrdenCobro ordenConIntento(String referencia) {
        sitio(cliente(10), "tienda", trimestral, new Fecha(2026, 11, 1));
        servicio.generarOrdenesDelCiclo(HOY);
        OrdenCobro orden = ordenDe(10);
        orden.registrarIntento(new Pago(orden.calcularTotal(), "VISA **** 1111", referencia, FechaHora.ahora()));
        ReflectionTestUtils.setField(orden, "id", 77);
        when(repositorio.buscarPorReferenciaPago(referencia)).thenReturn(Optional.of(orden));
        when(repositorio.buscarPorIdParaActualizar(77)).thenReturn(Optional.of(orden));
        return orden;
    }

    private static RespuestaPasarela aprobada() {
        return new RespuestaPasarela(EstadoPago.APROBADO, "AUT000123", "00", "Transacción aprobada.");
    }

    private static RespuestaPasarela rechazada() {
        return new RespuestaPasarela(EstadoPago.RECHAZADO, null, "51", "Fondos insuficientes.");
    }

    @Test
    void registrarResultadoAprobadoPagaLaOrdenYAsignaComprobante() {
        OrdenCobro orden = ordenConIntento("REF-1");

        servicio.registrarResultado("REF-1", aprobada());

        Pago pago = orden.buscarPago("REF-1");
        assertEquals(EstadoPago.APROBADO, pago.getEstado());
        assertEquals("AUT000123", pago.getCodigoAutorizacion());
        assertEquals("00", pago.getCodigoRespuesta());
        assertEquals(EstadoOrdenCobro.PAGADA, orden.getEstado());
        assertEquals("CP-" + orden.getNumero().substring(3) + "-1", pago.getNumeroComprobante());
        verify(repositorio).actualizar(orden);
    }

    @Test
    void registrarResultadoRechazadoDejaLaOrdenPendiente() {
        OrdenCobro orden = ordenConIntento("REF-2");

        servicio.registrarResultado("REF-2", rechazada());

        Pago pago = orden.buscarPago("REF-2");
        assertEquals(EstadoPago.RECHAZADO, pago.getEstado());
        assertEquals("51", pago.getCodigoRespuesta());
        assertNull(pago.getNumeroComprobante());
        assertEquals(EstadoOrdenCobro.PENDIENTE, orden.getEstado());
    }

    @Test
    void unSegundoResultadoNoSobrescribeElPrimero() {
        OrdenCobro orden = ordenConIntento("REF-3");
        servicio.registrarResultado("REF-3", aprobada());
        String comprobante = orden.buscarPago("REF-3").getNumeroComprobante();

        servicio.registrarResultado("REF-3", rechazada());
        servicio.registrarResultado("REF-3", new RespuestaPasarela(EstadoPago.APROBADO, "OTRO", "00", "x"));

        Pago pago = orden.buscarPago("REF-3");
        assertEquals(EstadoPago.APROBADO, pago.getEstado());
        assertEquals("AUT000123", pago.getCodigoAutorizacion());
        assertEquals(comprobante, pago.getNumeroComprobante());
        verify(repositorio, times(1)).actualizar(orden);
    }

    @Test
    void unaRespuestaNoDefinitivaNoCambiaElPago() {
        OrdenCobro orden = ordenConIntento("REF-4");

        servicio.registrarResultado("REF-4",
                new RespuestaPasarela(EstadoPago.EN_VERIFICACION, null, "09", "En verificación."));

        assertEquals(EstadoPago.EN_VERIFICACION, orden.buscarPago("REF-4").getEstado());
        verify(repositorio, never()).actualizar(any());
    }

    @Test
    void registrarResultadoValidaLosArgumentosYLaReferencia() {
        when(repositorio.buscarPorReferenciaPago("NO-EXISTE")).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> servicio.registrarResultado("NO-EXISTE", aprobada()));
        assertThrows(IllegalArgumentException.class, () -> servicio.registrarResultado(" ", aprobada()));
        assertThrows(IllegalArgumentException.class, () -> servicio.registrarResultado("REF", null));
    }

    @Test
    void actualizarPagoEnVerificacionConsultaLaPasarelaYRegistraElResultado() {
        OrdenCobro orden = ordenConIntento("REF-5");
        when(pasarela.consultarEstado("REF-5")).thenReturn(
                new RespuestaPasarela(EstadoPago.EN_VERIFICACION, null, "09", "En verificación."),
                aprobada());

        assertEquals(EstadoPago.EN_VERIFICACION, servicio.actualizarPagoEnVerificacion("REF-5").getEstado());
        assertEquals(EstadoOrdenCobro.PENDIENTE, orden.getEstado());
        Pago resuelto = servicio.actualizarPagoEnVerificacion("REF-5");
        assertEquals(EstadoPago.APROBADO, resuelto.getEstado());
        assertEquals(EstadoOrdenCobro.PAGADA, orden.getEstado());

        servicio.actualizarPagoEnVerificacion("REF-5");
        verify(pasarela, times(2)).consultarEstado("REF-5");
    }

    @Test
    void actualizarPagoEnVerificacionBloqueaLaOrdenAntesDeConsultarLaPasarela() {
        ordenConIntento("REF-6");
        when(pasarela.consultarEstado("REF-6")).thenReturn(aprobada());

        servicio.actualizarPagoEnVerificacion("REF-6");

        org.mockito.InOrder orden = org.mockito.Mockito.inOrder(repositorio, pasarela);
        orden.verify(repositorio).buscarPorIdParaActualizar(77);
        orden.verify(pasarela).consultarEstado("REF-6");
    }
}
