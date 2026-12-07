package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod08.dominio.Inconsistencia;
import co.edu.udistrital.chibchaweb.mod08.dominio.RegistroLegado;
import java.util.List;

public record VistaRegistroLegado(
        Integer numeroLinea,
        String tipo,
        String claveLegada,
        String contenido,
        String clasificacion,
        Boolean consolidado,
        List<VistaInconsistencia> inconsistencias) {

    public record VistaInconsistencia(String regla, String clasificacionSiFalla, String detalle) {

        static VistaInconsistencia de(Inconsistencia inconsistencia) {
            return new VistaInconsistencia(inconsistencia.getRegla().getCodigo(),
                    inconsistencia.getRegla().getClasificacionSiFalla().name(), inconsistencia.getDetalle());
        }
    }

    public static VistaRegistroLegado de(RegistroLegado registro) {
        return new VistaRegistroLegado(
                registro.getNumeroLinea(),
                registro.getTipo().name(),
                registro.getClaveLegada(),
                registro.obtenerContenidoEnmascarado(),
                registro.getClasificacion().name(),
                registro.getConsolidado(),
                registro.getInconsistencias().stream().map(VistaInconsistencia::de).toList());
    }
}
