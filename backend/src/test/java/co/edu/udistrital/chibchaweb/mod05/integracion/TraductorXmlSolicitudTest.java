package co.edu.udistrital.chibchaweb.mod05.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoContacto;
import co.edu.udistrital.chibchaweb.mod05.dominio.TipoSolicitud;
import java.io.StringReader;
import java.util.List;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.SchemaFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

class TraductorXmlSolicitudTest {

    private static final Direccion DIRECCION = new Direccion("Calle 11 # 10-35", "Sogamoso", "Boyaca", "152210", "CO");

    private TraductorXmlSolicitud traductor;

    @BeforeEach
    void preparar() {
        traductor = new TraductorXmlSolicitud("1.0");
    }

    private static ContactoDominio contacto(TipoContacto tipo, String nombre, String organizacion) {
        ContactoDominio contacto = new ContactoDominio(tipo, nombre, "contacto@correo.co", "+573001234567", DIRECCION);
        contacto.asignarOrganizacion(organizacion);
        return contacto;
    }

    private static SolicitudDominio solicitud(TipoSolicitud tipo, String nombreTitular) {
        Registrador registrador = new Registrador("Registro Andino", "https://epp.andino.co", "boveda:andino", ".co");
        SolicitudDominio solicitud = new SolicitudDominio("SD-2026-000123", tipo, "tienda.co", 2, mock(Cliente.class),
                mock(SitioWeb.class), registrador, contacto(TipoContacto.TITULAR, nombreTitular, "Tienda SAS"));
        solicitud.agregarContacto(contacto(TipoContacto.TECNICO, "Ana Perez", null));
        return solicitud;
    }

    private static Document analizar(String xml) throws Exception {
        DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
        fabrica.setNamespaceAware(true);
        return fabrica.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    @Test
    void elXmlGeneradoValidaContraElXsdDelEquipo() throws Exception {
        String xml = traductor.generar(solicitud(TipoSolicitud.REGISTRO, "Laura Gomez"));
        assertEquals(List.of(), traductor.validar(xml));
        var fabrica = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        var esquema = fabrica.newSchema(new StreamSource(
                getClass().getResourceAsStream("/xsd/solicitud-dominio-1.0.xsd")));
        esquema.newValidator().validate(new StreamSource(new StringReader(xml)));
    }

    @Test
    void usaElEspacioDeNombresLaDireccionYNoViajanSolicitanteNiRegistrador() throws Exception {
        String xml = traductor.generar(solicitud(TipoSolicitud.REGISTRO, "Laura Gomez"));
        Document documento = analizar(xml);
        assertEquals("urn:chibchaweb:registrador:solicitud-dominio:1.0", documento.getDocumentElement().getNamespaceURI());
        assertEquals("1.0", documento.getDocumentElement().getAttribute("version"));
        NodeList direcciones = documento.getElementsByTagNameNS(TraductorXmlSolicitud.ESPACIO_NOMBRES, "direccion");
        assertEquals(2, direcciones.getLength());
        assertEquals("Sogamoso", documento.getElementsByTagNameNS(TraductorXmlSolicitud.ESPACIO_NOMBRES, "ciudad")
                .item(0).getTextContent());
        assertEquals(0, documento.getElementsByTagNameNS("*", "codigoAutorizacionTransferencia").getLength());
        assertEquals(0, documento.getElementsByTagNameNS("*", "solicitante").getLength());
        assertEquals(0, documento.getElementsByTagNameNS("*", "registrador").getLength());
        assertFalse(xml.contains("Registro Andino"));
        assertTrue(xml.startsWith("<?xml"));
        assertTrue(xml.contains("UTF-8"));
    }

    @Test
    void laTransferenciaLlevaElCodigoDeAutorizacion() throws Exception {
        SolicitudDominio transferencia = solicitud(TipoSolicitud.TRANSFERENCIA, "Laura Gomez");
        transferencia.setCodigoAutorizacionTransferencia("Tr4nsf-8KQ2");
        String xml = traductor.generar(transferencia);
        assertEquals(List.of(), traductor.validar(xml));
        assertEquals("Tr4nsf-8KQ2", analizar(xml)
                .getElementsByTagNameNS("*", "codigoAutorizacionTransferencia").item(0).getTextContent());
    }

    @Test
    void laTransferenciaSinCodigoSeRechazaAlGenerar() {
        SolicitudDominio transferencia = solicitud(TipoSolicitud.TRANSFERENCIA, "Laura Gomez");
        assertThrows(IllegalArgumentException.class, () -> traductor.generar(transferencia));
    }

    @Test
    void sinContactoTitularSeRechazaAlGenerar() {
        SolicitudDominio solicitud = solicitud(TipoSolicitud.REGISTRO, "Laura Gomez");
        @SuppressWarnings("unchecked")
        Map<TipoContacto, ContactoDominio> contactos =
                (Map<TipoContacto, ContactoDominio>) ReflectionTestUtils.getField(solicitud, "contactos");
        contactos.remove(TipoContacto.TITULAR);
        assertThrows(IllegalArgumentException.class, () -> traductor.generar(solicitud));
    }

    @Test
    void escapaLosDatosPersonalesYConservaLosAcentos() throws Exception {
        String nombre = "José <Núñez> & \"Hijos\" 'SAS'";
        String xml = traductor.generar(solicitud(TipoSolicitud.REGISTRO, nombre));
        assertFalse(xml.contains("<Núñez>"));
        assertEquals(List.of(), traductor.validar(xml));
        assertEquals(nombre, analizar(xml).getElementsByTagNameNS("*", "nombre").item(0).getTextContent());
    }

    @Test
    void unNombreDeOchentayUnCaracteresNoPasaLaValidacionDelEsquema() {
        String xml = traductor.generar(solicitud(TipoSolicitud.REGISTRO, "Laura Gomez"))
                .replace("Laura Gomez", "a".repeat(81));
        List<String> errores = traductor.validar(xml);
        assertFalse(errores.isEmpty());
    }

    @Test
    void elXmlConCamposDeMasOIncompletoNoValida() {
        String xml = traductor.generar(solicitud(TipoSolicitud.REGISTRO, "Laura Gomez"));
        assertFalse(traductor.validar(xml.replace("<periodoAnios>2</periodoAnios>", "<periodoAnios>11</periodoAnios>")).isEmpty());
        assertFalse(traductor.validar(xml.replace("</tipo>", "</tipo><idSolicitante>7</idSolicitante>")).isEmpty());
        assertFalse(traductor.validar(xml.replace("xmlns=\"" + TraductorXmlSolicitud.ESPACIO_NOMBRES + "\"", "")).isEmpty());
        assertFalse(traductor.validar("").isEmpty());
        assertFalse(traductor.validar(null).isEmpty());
        assertFalse(traductor.validar("<solicitud>").isEmpty());
        assertFalse(traductor.validar("esto no es xml").isEmpty());
    }

    @Test
    void rechazaDoctypeYEntidadesExternasAlLeer() {
        String xxe = "<?xml version=\"1.0\"?><!DOCTYPE solicitud [<!ENTITY e SYSTEM \"file:///etc/passwd\">]>"
                + "<solicitud xmlns=\"" + TraductorXmlSolicitud.ESPACIO_NOMBRES + "\" version=\"1.0\">&e;</solicitud>";
        List<String> errores = traductor.validar(xxe);
        assertFalse(errores.isEmpty());
        assertTrue(errores.get(0).contains("DOCTYPE"));
        String bomba = "<?xml version=\"1.0\"?><!DOCTYPE s [<!ENTITY a \"aaaa\"><!ENTITY b \"&a;&a;&a;&a;\">]><s>&b;</s>";
        assertFalse(traductor.validar(bomba).isEmpty());
    }

    @Test
    void laVersionDelEsquemaDebeExistir() {
        assertThrows(IllegalArgumentException.class, () -> new TraductorXmlSolicitud("../../etc"));
        assertThrows(IllegalArgumentException.class, () -> new TraductorXmlSolicitud("9.9"));
        assertThrows(IllegalArgumentException.class, () -> new TraductorXmlSolicitud(null));
    }

    @Test
    void losErroresDelEsquemaNombranElCampoSinRepetirElValorOfensivo() {
        String xml = traductor.generar(solicitud(TipoSolicitud.REGISTRO, "Laura Gomez"))
                .replace("<periodoAnios>2</periodoAnios>", "<periodoAnios>valor-secreto-99</periodoAnios>")
                .replace("Laura Gomez", "Z".repeat(81));
        List<String> errores = traductor.validar(xml);
        assertFalse(errores.isEmpty());
        String todo = String.join(" | ", errores);
        assertTrue(todo.contains("'periodoAnios'"), todo);
        assertTrue(todo.contains("'nombre'"), todo);
        assertFalse(todo.contains("valor-secreto-99"), todo);
        assertFalse(todo.contains("ZZZZ"), todo);
        assertFalse(todo.contains("'" + "valor"), todo);
    }
}
