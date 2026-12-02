package co.edu.udistrital.chibchaweb.mod05.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioSitioWeb;
import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.CriterioBusquedaSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.EstadoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.RepositorioSolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.integracion.ExcepcionPasarelaRegistrador;
import co.edu.udistrital.chibchaweb.mod05.integracion.PasarelaRegistrador;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicioSolicitudDominioImplTest {

    private RepositorioSolicitudDominio repositorio;
    private ServicioSitioWeb servicioSitioWeb;
    private PasarelaRegistrador pasarela;
    private ServicioSolicitudDominioImpl servicio;
    private Cliente cliente;
    private SitioWeb sitio;
    private Registrador registrador;

    @BeforeEach
    void preparar() {
        repositorio = mock(RepositorioSolicitudDominio.class);
        servicioSitioWeb = mock(ServicioSitioWeb.class);
        pasarela = mock(PasarelaRegistrador.class);
        servicio = new ServicioSolicitudDominioImpl(repositorio, servicioSitioWeb, pasarela);
        cliente = mock(Cliente.class);
        when(cliente.getId()).thenReturn(7);
        when(cliente.estaActivo()).thenReturn(true);
        sitio = mock(SitioWeb.class);
        when(sitio.getId()).thenReturn(3);
        when(servicioSitioWeb.buscarPorCliente(7)).thenReturn(List.of(sitio));
        registrador = new Registrador("Registro Andino", "https://epp.andino.co", "boveda:andino", ".co");
        when(repositorio.existeEnCurso(any())).thenReturn(false);
        when(repositorio.siguienteNumero()).thenReturn("SD-2026-000100");
        when(repositorio.guardar(any())).thenAnswer(i -> i.getArgument(0));
    }

    private SolicitudDominio solicitud(TipoSolicitud tipo, String dominio) {
        ContactoDominio titular = new ContactoDominio(TipoContacto.TITULAR, "Laura Gomez", "laura@correo.co",
                "+573001234567", new Direccion("Calle 11 # 10-35", "Sogamoso", "Boyaca", "152210", "CO"));
        return new SolicitudDominio(null, tipo, dominio, 1, cliente, sitio, registrador, titular);
    }

    @Test
    void registraLaSolicitudConNumeroYFecha() {
        SolicitudDominio solicitud = solicitud(TipoSolicitud.REGISTRO, "tienda.co");
        solicitud.setCodigoAutorizacionTransferencia("sobrante");
        SolicitudDominio guardada = servicio.registrar(solicitud);
        assertSame(solicitud, guardada);
        assertEquals("SD-2026-000100", guardada.getNumero());
        assertNotNull(guardada.getFechaSolicitud());
        assertEquals(EstadoSolicitud.REGISTRADA, guardada.getEstado());
        assertNull(guardada.getCodigoAutorizacionTransferencia());
    }

    @Test
    void rechazaDominioRegistradoOEnCurso() {
        when(repositorio.existeEnCurso("tienda.co")).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> servicio.registrar(solicitud(TipoSolicitud.REGISTRO, "tienda.co")));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void rechazaRegistradorQueNoManejaLaExtensionOInactivo() {
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(solicitud(TipoSolicitud.REGISTRO, "tienda.com")));
        registrador.desactivar();
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(solicitud(TipoSolicitud.REGISTRO, "tienda.co")));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void rechazaTransferenciaSinCodigoYNombreInvalido() {
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(solicitud(TipoSolicitud.TRANSFERENCIA, "tienda.co")));
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(solicitud(TipoSolicitud.REGISTRO, "tienda con espacio.co")));
        SolicitudDominio conCodigo = solicitud(TipoSolicitud.TRANSFERENCIA, "tienda.co");
        conCodigo.setCodigoAutorizacionTransferencia(" abc123 ");
        assertEquals("abc123", servicio.registrar(conCodigo).getCodigoAutorizacionTransferencia());
    }

    @Test
    void rechazaSitioAjenoYClienteInactivo() {
        when(servicioSitioWeb.buscarPorCliente(7)).thenReturn(List.of());
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(solicitud(TipoSolicitud.REGISTRO, "tienda.co")));
        when(cliente.estaActivo()).thenReturn(false);
        assertThrows(IllegalStateException.class, () -> servicio.registrar(solicitud(TipoSolicitud.REGISTRO, "tienda.co")));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void enviarDejaLaSolicitudEnviadaConElAcuse() {
        SolicitudDominio solicitud = solicitud(TipoSolicitud.REGISTRO, "tienda.co");
        solicitud.setNumero("SD-2026-000100");
        when(repositorio.buscarPorIdParaActualizar(5)).thenReturn(Optional.of(solicitud));
        when(pasarela.enviar(solicitud)).thenReturn("SIM-SD-2026-000100");
        assertEquals("SIM-SD-2026-000100", servicio.enviar(5));
        assertEquals(EstadoSolicitud.ENVIADA, solicitud.getEstado());
        assertEquals("SIM-SD-2026-000100", solicitud.getAcuseRecibo());
        assertNotNull(solicitud.getFechaEnvio());
        verify(repositorio).actualizar(solicitud);
    }

    @Test
    void sinAcuseLaSolicitudSiguesiendoRegistrada() {
        SolicitudDominio solicitud = solicitud(TipoSolicitud.REGISTRO, "tienda.co");
        when(repositorio.buscarPorIdParaActualizar(5)).thenReturn(Optional.of(solicitud));
        when(pasarela.enviar(solicitud)).thenReturn(null);
        assertThrows(ExcepcionPasarelaRegistrador.class, () -> servicio.enviar(5));
        assertEquals(EstadoSolicitud.REGISTRADA, solicitud.getEstado());
        verify(repositorio, never()).actualizar(any());
    }

    @Test
    void enviarFallaSiNoExisteOYaFueEnviada() {
        when(repositorio.buscarPorIdParaActualizar(9)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> servicio.enviar(9));
        SolicitudDominio enviada = solicitud(TipoSolicitud.REGISTRO, "tienda.co");
        enviada.registrarEnvio("SIM-1", co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora.ahora());
        when(repositorio.buscarPorIdParaActualizar(5)).thenReturn(Optional.of(enviada));
        assertThrows(IllegalStateException.class, () -> servicio.enviar(5));
        verify(pasarela, never()).enviar(any());
    }

    @Test
    void consultarYBuscarDelegaEnElRepositorio() {
        CriterioBusquedaSolicitud criterio = new CriterioBusquedaSolicitud(1);
        SolicitudDominio solicitud = solicitud(TipoSolicitud.REGISTRO, "tienda.co");
        when(repositorio.buscarPorCriterio(criterio)).thenReturn(List.of(solicitud));
        when(repositorio.buscarPorId(5)).thenReturn(Optional.of(solicitud));
        assertEquals(List.of(solicitud), servicio.consultar(criterio));
        assertSame(solicitud, servicio.buscarPorId(5).orElseThrow());
    }

    @Test
    void registrarRechazaSolicitudSinSolicitanteSitioORegistrador() {
        for (String parte : List.of("solicitante", "sitio", "registrador")) {
            SolicitudDominio incompleta = mock(SolicitudDominio.class);
            when(incompleta.getSolicitante()).thenReturn("solicitante".equals(parte) ? null : cliente);
            when(incompleta.getSitioWeb()).thenReturn("sitio".equals(parte) ? null : sitio);
            when(incompleta.getRegistrador()).thenReturn("registrador".equals(parte) ? null : registrador);
            assertThrows(IllegalArgumentException.class, () -> servicio.registrar(incompleta));
        }
        assertThrows(IllegalArgumentException.class, () -> servicio.registrar(null));
        verify(repositorio, never()).guardar(any());
    }

    @Test
    void enviarTomaLaSolicitudConBloqueoPesimista() {
        SolicitudDominio solicitud = solicitud(TipoSolicitud.REGISTRO, "tienda.co");
        when(repositorio.buscarPorIdParaActualizar(5)).thenReturn(Optional.of(solicitud));
        when(pasarela.enviar(solicitud)).thenReturn("SIM-1");
        servicio.enviar(5);
        verify(repositorio).buscarPorIdParaActualizar(5);
        verify(repositorio, never()).buscarPorId(any());
    }
}
