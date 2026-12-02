package co.edu.udistrital.chibchaweb.mod02.servicio;

import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import java.util.Optional;

public interface ServicioDistribuidor {

    Distribuidor crear(Distribuidor distribuidor);

    void asociarCliente(Integer idDistribuidor, Integer idCliente);

    Optional<Distribuidor> buscarPorId(Integer idDistribuidor);
}
