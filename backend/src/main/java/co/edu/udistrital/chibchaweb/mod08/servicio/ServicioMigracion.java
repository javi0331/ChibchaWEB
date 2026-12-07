package co.edu.udistrital.chibchaweb.mod08.servicio;

import co.edu.udistrital.chibchaweb.mod08.dominio.LoteMigracion;
import co.edu.udistrital.chibchaweb.mod08.dominio.RegistroLegado;
import co.edu.udistrital.chibchaweb.mod08.integracion.FuenteDatosLegados.LineaRechazada;
import java.util.List;

public interface ServicioMigracion {

    LoteMigracion cargar(String nombreArchivo);

    LoteMigracion validar(Integer idLote);

    List<RegistroLegado> obtenerInconsistencias(Integer idLote);

    LoteMigracion consolidar(Integer idLote);

    ResultadoCarga cargarConRechazos(String nombreArchivo);

    LoteMigracion consultarLote(Integer idLote);

    record ResultadoCarga(LoteMigracion lote, List<LineaRechazada> rechazadas) {
    }
}
