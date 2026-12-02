package co.edu.udistrital.chibchaweb.mod05.integracion;

import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TraductorXmlSolicitud {

    public static final String ESPACIO_NOMBRES = "urn:chibchaweb:registrador:solicitud-dominio:1.0";

    private static final String PATRON_VERSION = "\\d{1,3}\\.\\d{1,3}";
    private static final int ERRORES_MAXIMOS = 20;
    private static final Pattern ENTRE_COMILLAS = Pattern.compile("'([^']*)'");
    private static final Pattern NOMBRE_SEGURO = Pattern.compile("[A-Za-z][A-Za-z0-9_.-]{0,40}");
    private static final String GENERICO = "El documento no cumple el esquema.";
    private static final Pattern CODIGO_ESQUEMA = Pattern.compile("^(cvc-[A-Za-z0-9.-]+)");
    private static final Pattern VALOR_SIN_CAMPO = Pattern.compile("^cvc-(pattern|length|minLength|maxLength|enumeration|datatype|minInclusive|maxInclusive|minExclusive|maxExclusive|totalDigits|fractionDigits)");

    private final String versionEsquema;
    private final Schema esquema;

    public TraductorXmlSolicitud(@Value("${chibchaweb.registrador.version-esquema:1.0}") String versionEsquema) {
        if (versionEsquema == null || !versionEsquema.matches(PATRON_VERSION)) {
            throw new IllegalArgumentException("La versión del esquema XML no es válida.");
        }
        this.versionEsquema = versionEsquema;
        this.esquema = cargarEsquema(versionEsquema);
    }

    public String generar(SolicitudDominio solicitud) {
        solicitud.verificarReglas();
        try {
            Document documento = nuevoConstructor().newDocument();
            Element raiz = documento.createElementNS(ESPACIO_NOMBRES, "solicitud");
            raiz.setAttribute("version", versionEsquema);
            documento.appendChild(raiz);
            agregar(documento, raiz, "numero", solicitud.getNumero());
            agregar(documento, raiz, "tipo", solicitud.getTipo().name());
            agregar(documento, raiz, "dominio", solicitud.getNombreDominio());
            agregar(documento, raiz, "periodoAnios", String.valueOf(solicitud.getPeriodoAnios()));
            agregar(documento, raiz, "codigoAutorizacionTransferencia", solicitud.getCodigoAutorizacionTransferencia());
            Element contactos = documento.createElementNS(ESPACIO_NOMBRES, "contactos");
            raiz.appendChild(contactos);
            for (ContactoDominio contacto : solicitud.getContactos().values()) {
                contactos.appendChild(armarContacto(documento, contacto));
            }
            return serializar(documento);
        } catch (ParserConfigurationException | javax.xml.transform.TransformerException e) {
            throw new ExcepcionPasarelaRegistrador("No se pudo armar el XML de la solicitud.", e);
        }
    }

    public List<String> validar(String xml) {
        List<String> errores = new ArrayList<>();
        if (xml == null || xml.isBlank()) {
            errores.add("El documento XML está vacío.");
            return errores;
        }
        Document documento;
        try {
            documento = nuevoConstructor().parse(new InputSource(new StringReader(xml)));
        } catch (SAXException | IOException | ParserConfigurationException e) {
            errores.add("El documento no es un XML bien formado o trae una declaración DOCTYPE o entidades, que no se admiten.");
            return errores;
        }
        try {
            Validator validador = esquema.newValidator();
            validador.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            validador.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            validador.setErrorHandler(new RecolectorErrores(errores));
            validador.validate(new DOMSource(documento));
        } catch (SAXException | IOException e) {
            if (errores.isEmpty()) {
                errores.add("No se pudo validar el documento contra el esquema " + versionEsquema + ".");
            }
        }
        return errores;
    }

    public RespuestaRegistrador interpretarRespuesta(String xml) {
        throw new UnsupportedOperationException("La interpretación de respuestas se implementa en el hito de MOD-05.");
    }

    private Element armarContacto(Document documento, ContactoDominio contacto) {
        Element elemento = documento.createElementNS(ESPACIO_NOMBRES, "contacto");
        elemento.setAttribute("tipo", contacto.getTipo().name());
        agregar(documento, elemento, "nombre", contacto.getNombre());
        agregar(documento, elemento, "organizacion", contacto.getOrganizacion());
        agregar(documento, elemento, "correo", contacto.getCorreo());
        agregar(documento, elemento, "telefono", contacto.getTelefono());
        Direccion direccion = contacto.getDireccion();
        Element postal = documento.createElementNS(ESPACIO_NOMBRES, "direccion");
        agregar(documento, postal, "lineaDireccion", direccion.getLineaDireccion().strip());
        agregar(documento, postal, "ciudad", direccion.getCiudad().strip());
        agregar(documento, postal, "region", direccion.getRegion().strip());
        String codigoPostal = direccion.getCodigoPostal();
        agregar(documento, postal, "codigoPostal",
                codigoPostal == null || codigoPostal.isBlank() ? null : codigoPostal.strip());
        agregar(documento, postal, "codigoPais", direccion.getCodigoPais());
        elemento.appendChild(postal);
        return elemento;
    }

    private void agregar(Document documento, Element padre, String nombre, String valor) {
        if (valor == null) {
            return;
        }
        Element elemento = documento.createElementNS(ESPACIO_NOMBRES, nombre);
        elemento.setTextContent(valor);
        padre.appendChild(elemento);
    }

    private static String serializar(Document documento) throws javax.xml.transform.TransformerException {
        TransformerFactory fabrica = TransformerFactory.newInstance();
        fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        fabrica.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        fabrica.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
        Transformer transformador = fabrica.newTransformer();
        transformador.setOutputProperty(OutputKeys.ENCODING, StandardCharsets.UTF_8.name());
        transformador.setOutputProperty(OutputKeys.INDENT, "yes");
        StringWriter salida = new StringWriter();
        transformador.transform(new DOMSource(documento), new StreamResult(salida));
        return salida.toString();
    }

    private static DocumentBuilder nuevoConstructor() throws ParserConfigurationException {
        DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
        fabrica.setNamespaceAware(true);
        fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        fabrica.setFeature("http://xml.org/sax/features/external-general-entities", false);
        fabrica.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        fabrica.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        fabrica.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        fabrica.setXIncludeAware(false);
        fabrica.setExpandEntityReferences(false);
        DocumentBuilder constructor = fabrica.newDocumentBuilder();
        constructor.setErrorHandler(new DefaultHandler());
        return constructor;
    }

    private static Schema cargarEsquema(String version) {
        String ruta = "/xsd/solicitud-dominio-" + version + ".xsd";
        try (InputStream xsd = TraductorXmlSolicitud.class.getResourceAsStream(ruta)) {
            if (xsd == null) {
                throw new IllegalArgumentException("No existe el esquema XML de la versión " + version + ".");
            }
            SchemaFactory fabrica = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            fabrica.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            fabrica.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            return fabrica.newSchema(new StreamSource(xsd));
        } catch (IOException | SAXException e) {
            throw new IllegalStateException("No se pudo cargar el esquema XML " + version + ".", e);
        }
    }

    private static final class RecolectorErrores implements org.xml.sax.ErrorHandler {

        private final List<String> errores;

        RecolectorErrores(List<String> errores) {
            this.errores = errores;
        }

        @Override
        public void warning(SAXParseException e) {
        }

        @Override
        public void error(SAXParseException e) {
            registrar(e);
        }

        @Override
        public void fatalError(SAXParseException e) throws SAXException {
            registrar(e);
            throw e;
        }

        private void registrar(SAXParseException e) {
            String descripcion = describir(e.getMessage());
            if (descripcion != null && errores.size() < ERRORES_MAXIMOS && !errores.contains(descripcion)) {
                errores.add(descripcion);
            }
        }

        private static String describir(String mensaje) {
            if (mensaje == null) {
                return "El documento no cumple el esquema.";
            }
            Matcher codigoEncontrado = CODIGO_ESQUEMA.matcher(mensaje);
            String codigo = codigoEncontrado.find() ? codigoEncontrado.group(1) : "";
            if (VALOR_SIN_CAMPO.matcher(codigo).find()) {
                return null;
            }
            List<String> citas = new ArrayList<>();
            Matcher cita = ENTRE_COMILLAS.matcher(mensaje);
            while (cita.find()) {
                citas.add(nombreLimpio(cita.group(1)));
            }
            switch (codigo) {
                case "cvc-type.3.1.3":
                    return citas.size() > 1 ? "El campo '" + citas.get(citas.size() - 1)
                            + "' tiene un valor que no cumple el esquema." : GENERICO;
                case "cvc-attribute.3":
                    return citas.size() > 3 ? "El atributo '" + citas.get(citas.size() - 3) + "' del elemento '"
                            + citas.get(citas.size() - 2) + "' tiene un valor que no cumple el esquema." : GENERICO;
                case "cvc-complex-type.2.4.b":
                    return citas.isEmpty() ? GENERICO : "Al elemento '" + citas.get(0) + "' le falta contenido obligatorio.";
                case "cvc-complex-type.2.4.a":
                case "cvc-complex-type.2.4.d":
                    return citas.isEmpty() ? GENERICO
                            : "El elemento '" + citas.get(0) + "' sobra, falta otro o está fuera de orden.";
                case "cvc-complex-type.3.2.2":
                    return citas.size() > 1 ? "El atributo '" + citas.get(0) + "' no se admite en el elemento '"
                            + citas.get(1) + "'." : GENERICO;
                case "cvc-complex-type.4":
                    return citas.size() > 1 ? "Falta el atributo '" + citas.get(0) + "' en el elemento '"
                            + citas.get(1) + "'." : GENERICO;
                case "cvc-complex-type.2.3":
                    return citas.isEmpty() ? GENERICO : "El elemento '" + citas.get(0) + "' no admite texto.";
                case "cvc-elt.1.a":
                    return citas.isEmpty() ? GENERICO : "No se reconoce el elemento '" + citas.get(0)
                            + "'; revisa el espacio de nombres del esquema.";
                default:
                    return codigo.isEmpty() ? GENERICO : "El documento no cumple el esquema (" + codigo + ").";
            }
        }

        private static String nombreLimpio(String cita) {
            int separador = cita.lastIndexOf("\":");
            String nombre = separador >= 0 ? cita.substring(separador + 2) : cita;
            String limpio = nombre.replace("{", "").replace("}", "");
            return NOMBRE_SEGURO.matcher(limpio).matches() ? limpio : "?";
        }
    }
}
