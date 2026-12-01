package co.edu.udistrital.chibchaweb.mod05.repositorio;

import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;

@Component
public class TraductorXmlSolicitud {

    private final String versionEsquema;

    public TraductorXmlSolicitud(@Value("${chibchaweb.registrador.version-esquema:1.0}") String versionEsquema) {
        this.versionEsquema = versionEsquema;
    }

    public String generar(SolicitudDominio solicitud) {
        try {
            DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
            fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            Document documento = fabrica.newDocumentBuilder().newDocument();
            Element raiz = documento.createElement("solicitud");
            raiz.setAttribute("version", versionEsquema);
            documento.appendChild(raiz);
            agregar(documento, raiz, "numero", solicitud.getNumero());
            agregar(documento, raiz, "tipo", solicitud.getTipo().name());
            agregar(documento, raiz, "dominio", solicitud.getNombreDominio());
            agregar(documento, raiz, "periodoAnios", String.valueOf(solicitud.getPeriodoAnios()));
            Element contactos = documento.createElement("contactos");
            raiz.appendChild(contactos);
            for (ContactoDominio contacto : solicitud.getContactos().values()) {
                Element elemento = documento.createElement("contacto");
                elemento.setAttribute("tipo", contacto.getTipo().name());
                agregar(documento, elemento, "nombre", contacto.getNombre());
                agregar(documento, elemento, "organizacion", contacto.getOrganizacion());
                agregar(documento, elemento, "correo", contacto.getCorreo());
                agregar(documento, elemento, "telefono", contacto.getTelefono());
                contactos.appendChild(elemento);
            }
            TransformerFactory transformadores = TransformerFactory.newInstance();
            transformadores.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            transformadores.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
            var transformador = transformadores.newTransformer();
            transformador.setOutputProperty(OutputKeys.INDENT, "yes");
            StringWriter salida = new StringWriter();
            transformador.transform(new DOMSource(documento), new StreamResult(salida));
            return salida.toString();
        } catch (Exception e) {
            throw new ExcepcionPasarelaRegistrador("No se pudo armar el XML de la solicitud.", e);
        }
    }

    public RespuestaRegistrador interpretarRespuesta(String xml) {
        throw new UnsupportedOperationException("La interpretación de respuestas se implementa en el hito de MOD-05.");
    }

    private void agregar(Document documento, Element padre, String nombre, String valor) {
        if (valor == null) {
            return;
        }
        Element elemento = documento.createElement(nombre);
        elemento.setTextContent(valor);
        padre.appendChild(elemento);
    }
}
