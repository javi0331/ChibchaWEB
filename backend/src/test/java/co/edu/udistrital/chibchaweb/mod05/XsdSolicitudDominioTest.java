package co.edu.udistrital.chibchaweb.mod05;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.xml.sax.SAXException;
import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class XsdSolicitudDominioTest {

    private static Schema esquema;

    @BeforeAll
    static void cargarEsquema() throws Exception {
        SchemaFactory fabrica = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        fabrica.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        fabrica.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        try (InputStream xsd = XsdSolicitudDominioTest.class.getResourceAsStream("/xsd/solicitud-dominio-1.0.xsd")) {
            esquema = fabrica.newSchema(new StreamSource(xsd));
        }
    }

    private static String leer(String ruta) throws IOException {
        try (InputStream entrada = XsdSolicitudDominioTest.class.getResourceAsStream(ruta)) {
            return new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void validar(String xml) throws SAXException, IOException {
        esquema.newValidator().validate(new StreamSource(new StringReader(xml)));
    }

    @Test
    void solicitudDeEjemploEsValida() throws Exception {
        String xml = leer("/xsd/solicitud-ejemplo.xml");
        assertDoesNotThrow(() -> validar(xml));
    }

    @Test
    void respuestaDeEjemploEsValida() throws Exception {
        String xml = leer("/xsd/respuesta-ejemplo.xml");
        assertDoesNotThrow(() -> validar(xml));
    }

    @Test
    void campoDesconocidoNoValida() throws Exception {
        String xml = leer("/xsd/solicitud-ejemplo.xml")
                .replace("<tipo>REGISTRO</tipo>", "<tipo>REGISTRO</tipo><idSolicitante>7</idSolicitante>");
        assertThrows(SAXException.class, () -> validar(xml));
    }

    @Test
    void periodoOnceNoValida() throws Exception {
        String xml = leer("/xsd/solicitud-ejemplo.xml")
                .replace("<periodoAnios>2</periodoAnios>", "<periodoAnios>11</periodoAnios>");
        assertThrows(SAXException.class, () -> validar(xml));
    }

    @Test
    void contactoRepetidoPorTipoNoValida() throws Exception {
        String xml = leer("/xsd/solicitud-ejemplo.xml").replace("tipo=\"TECNICO\"", "tipo=\"TITULAR\"");
        assertThrows(SAXException.class, () -> validar(xml));
    }
}
