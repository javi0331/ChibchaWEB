package co.edu.udistrital.chibchaweb.mod04.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.LineaCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.integracion.PasarelaPago;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebascobrotarjeta;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@Transactional
class ServicioCobroTarjetaTest {

    private static final String APROBADA = "4111111111111111";
    private static final String FONDOS_INSUFICIENTES = "4000000000000002";
    private static final String EN_VERIFICACION = "4000000000069999";
    private static final AtomicInteger CONSECUTIVO = new AtomicInteger(1);

    @Autowired
    private ServicioCobro servicioCobro;

    @Autowired
    private RepositorioOrdenCobro repositorioOrden;

    @Autowired
    private RepositorioCliente repositorioCliente;

    @MockitoSpyBean
    private PasarelaPago pasarela;

    @PersistenceContext
    private EntityManager entityManager;

    private Fecha hoy() {
        return FechaHora.ahora().getFecha();
    }

    private static Fecha masDias(Fecha fecha, int dias) {
        LocalDate resultado = LocalDate.of(fecha.getAnio(), fecha.getMes(), fecha.getDia()).plusDays(dias);
        return new Fecha(resultado.getYear(), resultado.getMonthValue(), resultado.getDayOfMonth());
    }

    private Cliente cliente(String numeroTarjeta, int anioVencimiento) {
        int n = CONSECUTIVO.getAndIncrement();
        return repositorioCliente.guardar(new Cliente(TipoDocumento.CC, "93000" + String.format("%05d", n), "Pago",
                "Prueba" + n, "pago.prueba" + n + "@cobro.co", "+573001112233",
                new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", "110111", "CO"),
                new TarjetaVisa(numeroTarjeta, "PAGO PRUEBA", 12, anioVencimiento),
                new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora())));
    }

    private Cliente cliente(String numeroTarjeta) {
        return cliente(numeroTarjeta, hoy().getAnio() + 3);
    }

    private OrdenCobro orden(Cliente pagador, Fecha generacion) {
        SitioWeb sitio = entityManager.createQuery("select s from SitioWeb s order by s.id", SitioWeb.class)
                .setMaxResults(1).getSingleResult();
        LineaCobro linea = new LineaCobro(sitio, new Periodo(new Fecha(2026, 1, 1), new Fecha(2026, 3, 31)),
                new Dinero(new BigDecimal("139900.50"), "COP"), "Chibcha-Oro trimestral");
        OrdenCobro orden = repositorioOrden.guardar(new OrdenCobro(repositorioOrden.siguienteNumero(), pagador,
                generacion, masDias(generacion, 15), linea));
        entityManager.flush();
        return orden;
    }

    private OrdenCobro recargar(OrdenCobro orden) {
        entityManager.flush();
        entityManager.clear();
        return repositorioOrden.buscarPorId(orden.getId()).orElseThrow();
    }

    @Test
    void laTarjetaAprobadaPagaLaOrdenYGuardaElMedioEnmascarado() {
        OrdenCobro orden = orden(cliente(APROBADA), hoy());

        Pago pago = servicioCobro.cobrarOrden(orden.getId()).orElseThrow();

        assertEquals(EstadoPago.APROBADO, pago.getEstado());
        assertNotNull(pago.getNumeroComprobante());
        assertEquals("VISA **** 1111", pago.getDescripcionMedioPago());
        assertFalse(pago.getDescripcionMedioPago().contains("4111"));
        assertEquals(0, new BigDecimal("139900.50").compareTo(pago.getMonto().getMonto()));
        OrdenCobro leida = recargar(orden);
        assertEquals(EstadoOrdenCobro.PAGADA, leida.getEstado());
        assertEquals(1, leida.getPagos().size());
        assertEquals(EstadoPago.APROBADO, leida.getPagos().get(0).getEstado());
        assertEquals("VISA **** 1111", leida.getPagos().get(0).getDescripcionMedioPago());
        assertTrue(leida.getPagos().get(0).getReferenciaTransaccion().startsWith("PG-"));
    }

    @Test
    void laTarjetaSinFondosRechazaElPagoYLaOrdenSigueSiendoPendiente() {
        OrdenCobro orden = orden(cliente(FONDOS_INSUFICIENTES), hoy());

        Pago pago = servicioCobro.cobrarOrden(orden.getId()).orElseThrow();

        assertEquals(EstadoPago.RECHAZADO, pago.getEstado());
        assertEquals("51", pago.getCodigoRespuesta());
        assertNull(pago.getNumeroComprobante());
        assertEquals("VISA **** 0002", pago.getDescripcionMedioPago());
        OrdenCobro leida = recargar(orden);
        assertEquals(EstadoOrdenCobro.PENDIENTE, leida.getEstado());
        assertEquals(EstadoPago.RECHAZADO, leida.getPagos().get(0).getEstado());
    }

    @Test
    void sinTarjetaVigenteNoCobraNiRegistraPago() {
        OrdenCobro orden = orden(cliente(APROBADA, hoy().getAnio() - 1), hoy());

        assertTrue(servicioCobro.cobrarOrden(orden.getId()).isEmpty());

        assertTrue(recargar(orden).getPagos().isEmpty());
        verify(pasarela, never()).cargar(any(), any(), any());
    }

    @Test
    void laOrdenInexistenteSeInformaYElIdNuloSeRechaza() {
        assertThrows(NoSuchElementException.class, () -> servicioCobro.cobrarOrden(987654));
        assertThrows(IllegalArgumentException.class, () -> servicioCobro.cobrarOrden(null));
        assertThrows(IllegalArgumentException.class, () -> servicioCobro.cobrarPendientes(null));
    }

    @Test
    void elCargoEnVerificacionNoSeRepiteYSeResuelveAlRefrescar() {
        OrdenCobro orden = orden(cliente(EN_VERIFICACION), hoy());

        Pago primero = servicioCobro.cobrarOrden(orden.getId()).orElseThrow();
        assertEquals(EstadoPago.EN_VERIFICACION, primero.getEstado());
        assertEquals(EstadoOrdenCobro.PENDIENTE, recargar(orden).getEstado());

        Pago repetido = servicioCobro.cobrarOrden(orden.getId()).orElseThrow();
        assertEquals(primero.getReferenciaTransaccion(), repetido.getReferenciaTransaccion());
        assertEquals(1, recargar(orden).getPagos().size());
        verify(pasarela, times(1)).cargar(any(), any(), any());

        String referencia = primero.getReferenciaTransaccion();
        assertEquals(EstadoPago.EN_VERIFICACION, servicioCobro.actualizarPagoEnVerificacion(referencia).getEstado());
        Pago resuelto = servicioCobro.actualizarPagoEnVerificacion(referencia);
        assertEquals(EstadoPago.APROBADO, resuelto.getEstado());
        assertNotNull(resuelto.getNumeroComprobante());
        assertEquals(EstadoOrdenCobro.PAGADA, recargar(orden).getEstado());
    }

    @Test
    void cobrarPendientesVerificaElPagoEnVerificacionHastaResolverlo() {
        Fecha fecha = hoy();
        OrdenCobro orden = orden(cliente(EN_VERIFICACION), fecha);

        assertEquals(0, servicioCobro.cobrarPendientes(fecha));
        assertEquals(EstadoPago.EN_VERIFICACION, recargar(orden).getPagos().get(0).getEstado());
        verify(pasarela, times(1)).cargar(any(), any(), any());
        verify(pasarela, never()).consultarEstado(any());

        assertEquals(0, servicioCobro.cobrarPendientes(fecha));
        verify(pasarela, times(1)).consultarEstado(any());
        assertEquals(EstadoPago.EN_VERIFICACION, recargar(orden).getPagos().get(0).getEstado());

        assertEquals(1, servicioCobro.cobrarPendientes(fecha));
        OrdenCobro pagada = recargar(orden);
        assertEquals(EstadoOrdenCobro.PAGADA, pagada.getEstado());
        assertEquals(1, pagada.getPagos().size());
        assertEquals(EstadoPago.APROBADO, pagada.getPagos().get(0).getEstado());
        assertNotNull(pagada.getPagos().get(0).getNumeroComprobante());
        verify(pasarela, times(1)).cargar(any(), any(), any());
        verify(pasarela, times(2)).consultarEstado(any());
        assertEquals(0, servicioCobro.cobrarPendientes(fecha));
        verify(pasarela, times(2)).consultarEstado(any());
    }

    @Test
    void unaOrdenPagadaNoSeVuelveACobrar() {
        OrdenCobro orden = orden(cliente(APROBADA), hoy());
        servicioCobro.cobrarOrden(orden.getId()).orElseThrow();

        assertTrue(servicioCobro.cobrarOrden(orden.getId()).isEmpty());

        OrdenCobro leida = recargar(orden);
        assertEquals(1, leida.getPagos().size());
        assertEquals(1, leida.getPagos().stream().filter(Pago::estaAprobado).count());
        verify(pasarela, times(1)).cargar(any(), any(), any());
        assertEquals(0, servicioCobro.cobrarPendientes(hoy()));
        verify(pasarela, times(1)).cargar(any(), any(), any());
    }

    @Test
    void cadaIntentoUsaUnaReferenciaDistinta() {
        OrdenCobro orden = orden(cliente(FONDOS_INSUFICIENTES), hoy());
        OrdenCobro otra = orden(cliente(FONDOS_INSUFICIENTES), hoy());
        Set<String> referencias = new HashSet<>();

        for (int i = 0; i < 3; i++) {
            Pago pago = servicioCobro.cobrarOrden(orden.getId()).orElseThrow();
            assertEquals(EstadoPago.RECHAZADO, pago.getEstado());
            referencias.add(pago.getReferenciaTransaccion());
        }
        referencias.add(servicioCobro.cobrarOrden(otra.getId()).orElseThrow().getReferenciaTransaccion());

        assertEquals(4, referencias.size());
        assertEquals(3, recargar(orden).getPagos().size());
    }

    @Test
    void cobrarPendientesCuentaSoloLasOrdenesQueQuedaronPagadas() {
        Fecha fecha = hoy();
        OrdenCobro aprobadaUno = orden(cliente(APROBADA), fecha);
        OrdenCobro aprobadaDos = orden(cliente(APROBADA), masDias(fecha, -5));
        OrdenCobro rechazada = orden(cliente(FONDOS_INSUFICIENTES), fecha);
        OrdenCobro sinTarjeta = orden(cliente(APROBADA, fecha.getAnio() - 1), fecha);
        OrdenCobro enVerificacion = orden(cliente(EN_VERIFICACION), fecha);
        OrdenCobro futura = orden(cliente(APROBADA), masDias(fecha, 30));

        assertEquals(2, servicioCobro.cobrarPendientes(fecha));

        assertEquals(EstadoOrdenCobro.PAGADA, recargar(aprobadaUno).getEstado());
        assertEquals(EstadoOrdenCobro.PAGADA, recargar(aprobadaDos).getEstado());
        OrdenCobro conRechazo = recargar(rechazada);
        assertEquals(EstadoOrdenCobro.PENDIENTE, conRechazo.getEstado());
        assertEquals(EstadoPago.RECHAZADO, conRechazo.getPagos().get(0).getEstado());
        assertTrue(recargar(sinTarjeta).getPagos().isEmpty());
        assertEquals(EstadoPago.EN_VERIFICACION, recargar(enVerificacion).getPagos().get(0).getEstado());
        assertTrue(recargar(futura).getPagos().isEmpty());
        assertEquals(EstadoOrdenCobro.PENDIENTE, recargar(futura).getEstado());
    }

    @Test
    void siLaPasarelaFallaElPagoQuedaEnVerificacionYElLoteSigue() {
        Fecha fecha = hoy();
        OrdenCobro caida = orden(cliente("4012888888881881"), fecha);
        OrdenCobro buena = orden(cliente(APROBADA), fecha);
        org.mockito.Mockito.doThrow(new IllegalStateException("pasarela caida")).when(pasarela)
                .cargar(org.mockito.ArgumentMatchers.argThat(t -> t.obtenerNumeroCompleto().endsWith("1881")),
                        any(), any());

        assertEquals(1, servicioCobro.cobrarPendientes(fecha));

        List<Pago> pagosCaida = recargar(caida).getPagos();
        assertEquals(1, pagosCaida.size());
        assertEquals(EstadoPago.EN_VERIFICACION, pagosCaida.get(0).getEstado());
        assertEquals(EstadoOrdenCobro.PAGADA, recargar(buena).getEstado());
        Optional<Pago> reintento = servicioCobro.cobrarOrden(caida.getId());
        assertEquals(pagosCaida.get(0).getReferenciaTransaccion(), reintento.orElseThrow().getReferenciaTransaccion());
    }
}
