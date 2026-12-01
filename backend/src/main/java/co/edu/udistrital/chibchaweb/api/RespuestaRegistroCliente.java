package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;

public record RespuestaRegistroCliente(Integer id, String nombres, String apellidos, String correo, String telefono,
                                       String nombreUsuario, String rol, String franquicia, String tarjeta) {

    public static RespuestaRegistroCliente de(Cliente cliente, String nombreUsuario, String rol, String franquicia) {
        TarjetaCredito tarjeta = (TarjetaCredito) cliente.getMediosPago().get(0);
        return new RespuestaRegistroCliente(cliente.getId(), cliente.getNombres(), cliente.getApellidos(),
                cliente.getCorreo(), cliente.getTelefono(), nombreUsuario, rol, franquicia,
                tarjeta.obtenerNumeroEnmascarado());
    }
}
