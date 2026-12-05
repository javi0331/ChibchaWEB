package co.edu.udistrital.chibchaweb.mod04.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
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
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class ServicioCobroImplLoteTest {

    private static final Fecha HOY = new Fecha(2026, 12, 5);

    private RepositorioOrdenCobro repositorio;
    private PasarelaPago pasarela;
    private ServicioCobroImpl servicio;
    private OrdenCobro averiada;
    private OrdenCobro buena;
    private OrdenCobro futura;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioOrdenCobro.class);
        pasarela = mock(PasarelaPago.class);
        servicio = new ServicioCobroImpl(repositorio, mock(ServicioSitioWeb.class), mock(ServicioDistribuidor.class),
                pasarela, new TransactionTemplate(mock(PlatformTransactionManager.class)), 15, true);
        averiada = orden(1, "OC-2026-000001", HOY);
        buena = orden(2, "OC-2026-000002", HOY);
        futura = orden(3, "OC-2026-000003", new Fecha(2026, 12, 20));
        when(repositorio.buscarPendientes()).thenReturn(List.of(averiada, buena, futura));
        when(repositorio.buscarPorIdParaActualizar(1)).thenThrow(new IllegalStateException("fallo simulado"));
        when(repositorio.buscarPorIdParaActualizar(2)).thenReturn(Optional.of(buena));
        when(repositorio.buscarPorIdParaActualizar(3)).thenReturn(Optional.of(futura));
        when(repositorio.buscarPorReferenciaPago(anyString())).thenAnswer(i -> List.of(averiada, buena, futura).stream()
                .filter(o -> o.buscarPago(i.getArgument(0)) != null).findFirst());
    }

    private OrdenCobro orden(int id, String numero, Fecha generacion) {
        Cliente pagador = new Cliente(TipoDocumento.CC, "10200" + id, "Pago", "Lote" + id, "lote" + id + "@cobro.co",
                "+573001112233", new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", "110111", "CO"),
                new TarjetaVisa("4111111111111111", "PAGO LOTE", 12, FechaHora.ahora().getFecha().getAnio() + 3),
                new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
        LineaCobro linea = new LineaCobro(mock(SitioWeb.class), new Periodo(new Fecha(2026, 1, 1), new Fecha(2026, 3, 31)),
                new Dinero(new BigDecimal("1000.00"), "COP"), "Chibcha-Oro");
        OrdenCobro orden = new OrdenCobro(numero, pagador, generacion, new Fecha(2027, 1, 31), linea);
        ReflectionTestUtils.setField(orden, "id", id);
        return orden;
    }

    @Test
    void elFalloDeUnaOrdenNoDetieneLasDemasYSoloCuentaLasPagadas() {
        when(pasarela.cargar(any(), any(), anyString()))
                .thenReturn(new RespuestaPasarela(EstadoPago.APROBADO, "AUT000001", "00", "Transaccion aprobada."));

        assertEquals(1, servicio.cobrarPendientes(HOY));

        assertEquals(EstadoOrdenCobro.PAGADA, buena.getEstado());
        assertEquals("VISA **** 1111", buena.getPagos().get(0).getDescripcionMedioPago());
        assertTrue(averiada.getPagos().isEmpty());
        assertTrue(futura.getPagos().isEmpty());
        verify(repositorio, never()).buscarPorIdParaActualizar(3);
    }

    @Test
    void siLaPasarelaLanzaUnaExcepcionElPagoQuedaEnVerificacionYNoSeCuenta() {
        when(pasarela.cargar(any(), any(), anyString())).thenThrow(new IllegalStateException("sin conexion"));

        assertEquals(0, servicio.cobrarPendientes(HOY));

        Pago pago = buena.getPagos().get(0);
        assertEquals(EstadoPago.EN_VERIFICACION, pago.getEstado());
        assertEquals(EstadoOrdenCobro.PENDIENTE, buena.getEstado());
        verify(repositorio).actualizar(buena);
        verify(pasarela).cargar(any(), any(), eq(pago.getReferenciaTransaccion()));
        verify(repositorio, never()).buscarPorIdParaActualizar(3);
    }
}
