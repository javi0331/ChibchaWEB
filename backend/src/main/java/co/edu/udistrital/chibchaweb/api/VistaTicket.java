package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod07.dominio.SeguimientoTicket;
import co.edu.udistrital.chibchaweb.mod07.dominio.Ticket;
import co.edu.udistrital.chibchaweb.mod07.dominio.TipoSeguimiento;
import java.util.List;

public record VistaTicket(
        Integer id,
        String consecutivo,
        String descripcion,
        String estado,
        String prioridad,
        String fechaApertura,
        String fechaCierre,
        String solucion,
        Integer idReportadoPor,
        String reportadoPor,
        Integer idSitioWeb,
        String sitioWeb,
        Integer idCategoria,
        String categoria,
        String nivel,
        String agenteAsignado,
        List<VistaSeguimiento> seguimientos) {

    public record VistaSeguimiento(String tipo, String descripcion, String fechaHora) {

        static VistaSeguimiento de(SeguimientoTicket seguimiento) {
            return new VistaSeguimiento(seguimiento.getTipo().name(), seguimiento.getDescripcion(),
                    seguimiento.getFechaHora().toString());
        }
    }

    public static VistaTicket de(Ticket t) {
        return de(t, false);
    }

    public static VistaTicket paraCliente(Ticket t) {
        return de(t, true);
    }

    private static VistaTicket de(Ticket t, boolean sinAccionesInternas) {
        return new VistaTicket(
                t.getId(),
                t.getConsecutivo(),
                t.getDescripcion(),
                t.getEstado().name(),
                t.getPrioridad().name(),
                texto(t.getFechaApertura()),
                texto(t.getFechaCierre()),
                t.getSolucion(),
                t.getReportadoPor().getId(),
                t.getReportadoPor().obtenerNombreCompleto(),
                t.getSitioAfectado().getId(),
                t.getSitioAfectado().getNombre(),
                t.getCategoria().getId(),
                t.getCategoria().getNombre(),
                t.getNivelActual() == null ? null : t.getNivelActual().getCodigo(),
                t.getAgenteAsignado() == null ? null : t.getAgenteAsignado().obtenerNombreCompleto(),
                t.getSeguimientos().stream()
                        .filter(seguimiento -> !sinAccionesInternas || seguimiento.getTipo() != TipoSeguimiento.ACCION)
                        .map(VistaSeguimiento::de).toList());
    }

    private static String texto(FechaHora fechaHora) {
        return fechaHora == null ? null : fechaHora.toString();
    }
}
