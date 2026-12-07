package co.edu.udistrital.chibchaweb.mod08.integracion;

import co.edu.udistrital.chibchaweb.mod08.dominio.RegistroLegado;
import java.util.List;

public interface FuenteDatosLegados {

    List<RegistroLegado> leer(String nombreArchivo);

    default ResultadoLectura leerConRechazos(String nombreArchivo) {
        return new ResultadoLectura(leer(nombreArchivo), List.of());
    }

    record LineaRechazada(Integer numeroLinea, String motivo) {
    }

    record ResultadoLectura(List<RegistroLegado> registros, List<LineaRechazada> rechazadas) {
    }
}
