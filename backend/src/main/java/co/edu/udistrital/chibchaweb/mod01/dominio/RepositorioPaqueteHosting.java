package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioPaqueteHosting {

    PaqueteHosting guardar(PaqueteHosting paquete);

    PaqueteHosting actualizar(PaqueteHosting paquete);

    Optional<PaqueteHosting> buscarPorId(Integer id);

    List<PaqueteHosting> listarActivos();
}
