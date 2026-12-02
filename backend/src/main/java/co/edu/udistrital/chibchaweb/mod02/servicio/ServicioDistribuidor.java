package co.edu.udistrital.chibchaweb.mod02.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import java.util.Optional;

public interface ServicioDistribuidor {

    Distribuidor crear(Distribuidor distribuidor);

    void asociarCliente(Integer idDistribuidor, Integer idCliente);

    Boolean reclasificar(Integer idDistribuidor, Fecha fecha);

    Optional<Distribuidor> buscarPorId(Integer idDistribuidor);
}
