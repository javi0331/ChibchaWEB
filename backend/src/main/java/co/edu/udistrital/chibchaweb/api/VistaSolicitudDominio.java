package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod05.dominio.ContactoDominio;
import co.edu.udistrital.chibchaweb.mod05.dominio.SolicitudDominio;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import java.util.List;

public record VistaSolicitudDominio(
        Integer id,
        String numero,
        String tipo,
        String nombreDominio,
        Integer periodoAnios,
        boolean tieneCodigoAutorizacion,
        String estado,
        String fechaSolicitud,
        String fechaEnvio,
        String acuseRecibo,
        String fechaRespuesta,
        String codigoRespuesta,
        String mensajeRespuesta,
        Integer idSolicitante,
        String solicitante,
        Integer idSitioWeb,
        String sitioWeb,
        Integer idRegistrador,
        String registrador,
        List<VistaContacto> contactos) {

    public record VistaContacto(String tipo, String nombre, String organizacion, String correo, String telefono) {

        static VistaContacto de(ContactoDominio contacto) {
            return new VistaContacto(contacto.getTipo().name(), contacto.getNombre(), contacto.getOrganizacion(),
                    contacto.getCorreo(), contacto.getTelefono());
        }
    }

    public static VistaSolicitudDominio de(SolicitudDominio s) {
        return new VistaSolicitudDominio(
                s.getId(),
                s.getNumero(),
                s.getTipo().name(),
                s.getNombreDominio(),
                s.getPeriodoAnios(),
                s.getCodigoAutorizacionTransferencia() != null,
                s.getEstado().name(),
                texto(s.getFechaSolicitud()),
                texto(s.getFechaEnvio()),
                s.getAcuseRecibo(),
                texto(s.getFechaRespuesta()),
                s.getCodigoRespuesta(),
                s.getMensajeRespuesta(),
                s.getSolicitante().getId(),
                s.getSolicitante().obtenerNombreCompleto(),
                s.getSitioWeb().getId(),
                s.getSitioWeb().getNombre(),
                s.getRegistrador().getId(),
                s.getRegistrador().getNombre(),
                s.getContactos().values().stream().map(VistaContacto::de).toList());
    }

    private static String texto(FechaHora fechaHora) {
        return fechaHora == null ? null : fechaHora.toString();
    }
}
