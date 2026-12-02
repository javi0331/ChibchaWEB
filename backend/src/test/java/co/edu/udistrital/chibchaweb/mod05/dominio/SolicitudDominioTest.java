package co.edu.udistrital.chibchaweb.mod05.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import org.junit.jupiter.api.Test;

class SolicitudDominioTest {

    static final Direccion DIRECCION = new Direccion("Calle 11 # 10-35", "Sogamoso", "Boyaca", "152210", "CO");

    static ContactoDominio contacto(TipoContacto tipo, String nombre) {
        return new ContactoDominio(tipo, nombre, "contacto@correo.co", "+573001234567", DIRECCION);
    }

    static SolicitudDominio solicitud(TipoSolicitud tipo) {
        Registrador registrador = new Registrador("Registro Andino", "https://epp.andino.co", "boveda:andino", ".co");
        return new SolicitudDominio(null, tipo, "Tienda.CO", 2, mock(Cliente.class), mock(SitioWeb.class),
                registrador, contacto(TipoContacto.TITULAR, "Laura Gomez"));
    }

    @Test
    void elContactoAceptaNombreDeHastaOchentaCaracteres() {
        ContactoDominio contacto = contacto(TipoContacto.TITULAR, "a".repeat(80));
        assertEquals(80, contacto.getNombre().length());
    }

    @Test
    void elContactoRechazaNombreDeOchentayUnCaracteresOVacio() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> contacto(TipoContacto.TITULAR, "a".repeat(81)));
        assertTrue(error.getMessage().contains("80"));
        assertThrows(IllegalArgumentException.class, () -> contacto(TipoContacto.TITULAR, "   "));
        assertThrows(IllegalArgumentException.class, () -> contacto(TipoContacto.TITULAR, null));
    }

    @Test
    void elContactoValidaCorreoTelefonoDireccionYTipo() {
        assertThrows(IllegalArgumentException.class, () -> new ContactoDominio(TipoContacto.TECNICO, "Ana", "sin-arroba",
                "+573001234567", DIRECCION));
        assertThrows(IllegalArgumentException.class, () -> new ContactoDominio(TipoContacto.TECNICO, "Ana", null,
                "+573001234567", DIRECCION));
        assertThrows(IllegalArgumentException.class, () -> new ContactoDominio(TipoContacto.TECNICO, "Ana", "a@b.co",
                "3001234567", DIRECCION));
        assertThrows(IllegalArgumentException.class, () -> new ContactoDominio(TipoContacto.TECNICO, "Ana", "a@b.co",
                "+573001234567", new Direccion("Calle", "B", "C", "12", "CO")));
        assertThrows(IllegalArgumentException.class, () -> new ContactoDominio(TipoContacto.TECNICO, "Ana", "a@b.co",
                "+573001234567", null));
        assertThrows(IllegalArgumentException.class, () -> new ContactoDominio(null, "Ana", "a@b.co",
                "+573001234567", DIRECCION));
    }

    @Test
    void laOrganizacionEsOpcionalYAcotada() {
        ContactoDominio contacto = contacto(TipoContacto.TECNICO, "Ana");
        assertNull(contacto.getOrganizacion());
        contacto.asignarOrganizacion("  Tienda SAS ");
        assertEquals("Tienda SAS", contacto.getOrganizacion());
        contacto.asignarOrganizacion("  ");
        assertNull(contacto.getOrganizacion());
        assertThrows(IllegalArgumentException.class, () -> contacto.asignarOrganizacion("x".repeat(121)));
    }

    @Test
    void laSolicitudNaceRegistradaConElTitularYEnMinusculas() {
        SolicitudDominio solicitud = solicitud(TipoSolicitud.REGISTRO);
        assertEquals(EstadoSolicitud.REGISTRADA, solicitud.getEstado());
        assertEquals("tienda.co", solicitud.getNombreDominio());
        assertEquals(".co", solicitud.obtenerExtension());
        assertTrue(solicitud.obtenerContacto(TipoContacto.TITULAR).isPresent());
        assertTrue(solicitud.obtenerContacto(TipoContacto.TECNICO).isEmpty());
        assertTrue(solicitud.estaEnCurso());
    }

    @Test
    void sinTitularOConPeriodoFueraDeRangoSeRechaza() {
        Registrador registrador = new Registrador("Registro Andino", "https://epp.andino.co", "boveda:andino", ".co");
        assertThrows(IllegalArgumentException.class, () -> new SolicitudDominio(null, TipoSolicitud.REGISTRO, "a.co", 1,
                mock(Cliente.class), mock(SitioWeb.class), registrador, null));
        assertThrows(IllegalArgumentException.class, () -> new SolicitudDominio(null, TipoSolicitud.REGISTRO, "a.co", 1,
                mock(Cliente.class), mock(SitioWeb.class), registrador, contacto(TipoContacto.TECNICO, "Ana")));
        assertThrows(IllegalArgumentException.class, () -> new SolicitudDominio(null, TipoSolicitud.REGISTRO, "a.co", 11,
                mock(Cliente.class), mock(SitioWeb.class), registrador, contacto(TipoContacto.TITULAR, "Ana")));
        assertThrows(IllegalArgumentException.class, () -> new SolicitudDominio(null, TipoSolicitud.REGISTRO, "a.co", 0,
                mock(Cliente.class), mock(SitioWeb.class), registrador, contacto(TipoContacto.TITULAR, "Ana")));
    }

    @Test
    void agregarContactoReemplazaElDelMismoTipo() {
        SolicitudDominio solicitud = solicitud(TipoSolicitud.REGISTRO);
        ContactoDominio primero = contacto(TipoContacto.TECNICO, "Ana");
        ContactoDominio segundo = contacto(TipoContacto.TECNICO, "Beto");
        solicitud.agregarContacto(primero);
        solicitud.agregarContacto(segundo);
        assertEquals(2, solicitud.getContactos().size());
        assertSame(segundo, solicitud.obtenerContacto(TipoContacto.TECNICO).orElseThrow());
    }

    @Test
    void laTransferenciaExigeElCodigoDeAutorizacion() {
        SolicitudDominio transferencia = solicitud(TipoSolicitud.TRANSFERENCIA);
        assertThrows(IllegalArgumentException.class, transferencia::verificarReglas);
        transferencia.setCodigoAutorizacionTransferencia("   ");
        assertThrows(IllegalArgumentException.class, transferencia::verificarReglas);
        transferencia.setCodigoAutorizacionTransferencia(" Tr4nsf-8KQ2 ");
        transferencia.verificarReglas();
        assertEquals("Tr4nsf-8KQ2", transferencia.getCodigoAutorizacionTransferencia());
        assertThrows(IllegalArgumentException.class,
                () -> transferencia.setCodigoAutorizacionTransferencia("x".repeat(51)));
        solicitud(TipoSolicitud.REGISTRO).verificarReglas();
    }

    @Test
    void estaEnCursoSoloEnEstadosAbiertos() {
        SolicitudDominio solicitud = solicitud(TipoSolicitud.REGISTRO);
        FechaHora ahora = new FechaHora(new Fecha(2026, 12, 2), 10, 0, 0);
        assertTrue(solicitud.estaEnCurso());
        solicitud.registrarEnvio("SIM-1", ahora);
        assertEquals(EstadoSolicitud.ENVIADA, solicitud.getEstado());
        assertTrue(solicitud.estaEnCurso());
        solicitud.registrarRespuesta(EstadoSolicitud.EN_TRAMITE, "1001", "En tramite", ahora);
        assertTrue(solicitud.estaEnCurso());
        solicitud.registrarRespuesta(EstadoSolicitud.RECHAZADA, "2302", "Rechazada", ahora);
        assertFalse(solicitud.estaEnCurso());
        assertThrows(IllegalStateException.class, () -> solicitud.registrarEnvio("SIM-2", ahora));
    }

    @Test
    void solicitanteSitioWebYRegistradorSonObligatorios() {
        Registrador registrador = new Registrador("Registro Andino", "https://epp.andino.co", "boveda:andino", ".co");
        ContactoDominio titular = contacto(TipoContacto.TITULAR, "Ana");
        assertThrows(IllegalArgumentException.class, () -> new SolicitudDominio(null, TipoSolicitud.REGISTRO, "a.co", 1,
                null, mock(SitioWeb.class), registrador, titular));
        assertThrows(IllegalArgumentException.class, () -> new SolicitudDominio(null, TipoSolicitud.REGISTRO, "a.co", 1,
                mock(Cliente.class), null, registrador, titular));
        assertThrows(IllegalArgumentException.class, () -> new SolicitudDominio(null, TipoSolicitud.REGISTRO, "a.co", 1,
                mock(Cliente.class), mock(SitioWeb.class), null, titular));
    }
}
