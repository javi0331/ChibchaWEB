package co.edu.udistrital.chibchaweb.mod05.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoSolicitud;
import co.edu.udistrital.chibchaweb.mod05.externo.ServicioWebRegistrador;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AdaptadorRegistradorXmlTest {

    @TempDir
    Path carpeta;

    private TraductorXmlSolicitud traductor;
    private ServicioWebRegistrador servicioWeb;
    private SolicitudDominio solicitud;

    @BeforeEach
    void preparar() {
        traductor = spy(new TraductorXmlSolicitud("1.0"));
        servicioWeb = spy(new ServicioWebRegistrador(carpeta.toString()));
        Registrador registrador = new Registrador("Registro Andino", "https://epp.andino.co", "boveda:andino", ".co");
        ContactoDominio titular = new ContactoDominio(TipoContacto.TITULAR, "Laura Gomez", "laura@correo.co",
                "+573001234567", new Direccion("Calle 11 # 10-35", "Sogamoso", "Boyaca", "152210", "CO"));
        solicitud = new SolicitudDominio("SD-2026-000123", TipoSolicitud.REGISTRO, "tienda.co", 1, mock(Cliente.class),
                mock(SitioWeb.class), registrador, titular);
    }

    @Test
    void depositaElXmlValidoEnLaCarpetaYDevuelveElAcuse() throws Exception {
        AdaptadorRegistradorXml adaptador = new AdaptadorRegistradorXml(traductor, servicioWeb, 30);
        assertEquals("SIM-SD-2026-000123", adaptador.enviar(solicitud));
        Path archivo = carpeta.resolve("SD-2026-000123.xml");
        assertTrue(Files.exists(archivo));
        String contenido = Files.readString(archivo, StandardCharsets.UTF_8);
        assertEquals(List.of(), traductor.validar(contenido));
        assertTrue(contenido.contains("Laura Gomez"));
    }

    @Test
    void unXmlQueNoCumpleElEsquemaNoSeEnviaNiSeEscribe() {
        org.mockito.Mockito.doReturn("<solicitud>incompleta</solicitud>").when(traductor).generar(any());
        AdaptadorRegistradorXml adaptador = new AdaptadorRegistradorXml(traductor, servicioWeb, 30);
        ExcepcionPasarelaRegistrador error = assertThrows(ExcepcionPasarelaRegistrador.class,
                () -> adaptador.enviar(solicitud));
        assertTrue(error.getMessage().contains("no cumple el esquema"));
        verify(servicioWeb, never()).recibirSolicitud(any(), any());
        assertTrue(carpeta.toFile().list().length == 0);
    }

    @Test
    void elTiempoDeEsperaDebeEstarEntre5y120() {
        assertThrows(IllegalArgumentException.class, () -> new AdaptadorRegistradorXml(traductor, servicioWeb, 4));
        assertThrows(IllegalArgumentException.class, () -> new AdaptadorRegistradorXml(traductor, servicioWeb, 121));
        assertThrows(IllegalArgumentException.class, () -> new AdaptadorRegistradorXml(traductor, servicioWeb, null));
        new AdaptadorRegistradorXml(traductor, servicioWeb, 5);
        new AdaptadorRegistradorXml(traductor, servicioWeb, 120);
    }

    @Test
    void sinAcuseDelServicioWebDevuelveNada() {
        ServicioWebRegistrador mudo = mock(ServicioWebRegistrador.class);
        when(mudo.recibirSolicitud(any(), any())).thenReturn(null);
        assertEquals(null, new AdaptadorRegistradorXml(traductor, mudo, 30).enviar(solicitud));
    }

    @Test
    void elMensajeDeErrorDelEsquemaLlevaElNumeroYElCampoPeroNoElValorNiDatosPersonales() {
        String xml = traductor.generar(solicitud).replace("Laura Gomez", "Q".repeat(90))
                .replace("<periodoAnios>1</periodoAnios>", "<periodoAnios>cien</periodoAnios>");
        org.mockito.Mockito.doReturn(xml).when(traductor).generar(any());
        AdaptadorRegistradorXml adaptador = new AdaptadorRegistradorXml(traductor, servicioWeb, 30);
        ExcepcionPasarelaRegistrador error = assertThrows(ExcepcionPasarelaRegistrador.class,
                () -> adaptador.enviar(solicitud));
        String mensaje = error.getMessage();
        assertTrue(mensaje.contains("SD-2026-000123"), mensaje);
        assertTrue(mensaje.contains("'periodoAnios'"), mensaje);
        assertTrue(mensaje.contains("'nombre'"), mensaje);
        assertFalse(mensaje.contains("cien"), mensaje);
        assertFalse(mensaje.contains("QQQQ"), mensaje);
        assertFalse(mensaje.contains("laura@correo.co"), mensaje);
        verify(servicioWeb, never()).recibirSolicitud(any(), any());
    }
}
