package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;

public record VistaTicketResumen(
        Integer id,
        String consecutivo,
        String descripcion,
        String estado,
        String prioridad,
        String fechaApertura,
        String fechaCierre,
        Integer idReportadoPor,
        String reportadoPor,
        String sitioWeb,
        String categoria,
        String nivel,
        String agenteAsignado) {

    public static VistaTicketResumen de(Ticket t) {
        return new VistaTicketResumen(
                t.getId(),
                t.getConsecutivo(),
                t.getDescripcion(),
                t.getEstado().name(),
                t.getPrioridad().name(),
                texto(t.getFechaApertura()),
                texto(t.getFechaCierre()),
                t.getReportadoPor().getId(),
                t.getReportadoPor().obtenerNombreCompleto(),
                t.getSitioAfectado().getNombre(),
                t.getCategoria().getNombre(),
                t.getNivelActual() == null ? null : t.getNivelActual().getCodigo(),
                t.getAgenteAsignado() == null ? null : t.getAgenteAsignado().obtenerNombreCompleto());
    }

    private static String texto(FechaHora fechaHora) {
        return fechaHora == null ? null : fechaHora.toString();
    }
}
