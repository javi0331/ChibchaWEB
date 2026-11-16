package co.edu.udistrital.chibchaweb.mod05.servicio;

import co.edu.udistrital.chibchaweb.mod05.dominio.Registrador;
import java.util.List;

public interface ServicioRegistrador {

    Registrador crear(Registrador registrador);

    Registrador actualizar(Registrador registrador);

    List<Registrador> listarActivos();

    List<Registrador> buscarPorExtension(String extension);
}
