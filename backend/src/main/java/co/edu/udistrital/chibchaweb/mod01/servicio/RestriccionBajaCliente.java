package co.edu.udistrital.chibchaweb.mod01.servicio;

import java.util.Optional;

public interface RestriccionBajaCliente {

    Optional<String> obtenerImpedimento(Integer idCliente);
}
