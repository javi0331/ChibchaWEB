package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;

public record VistaPagadorBusqueda(Integer id, String tipo, String nombre, String documento, String correo) {

    public static VistaPagadorBusqueda de(Cliente cliente) {
        return new VistaPagadorBusqueda(cliente.getId(), "CLIENTE", cliente.obtenerNombreCompleto(),
                cliente.getNumeroDocumento(), cliente.getCorreo());
    }

    public static VistaPagadorBusqueda de(Distribuidor distribuidor) {
        return new VistaPagadorBusqueda(distribuidor.getId(), "DISTRIBUIDOR", distribuidor.getRazonSocial(),
                distribuidor.getNumeroDocumento(), distribuidor.getCorreo());
    }
}
