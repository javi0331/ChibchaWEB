package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;

public record VistaClienteResumen(Integer id, String tipoDocumento, String numeroDocumento, String nombres,
                                  String apellidos, String correo, String telefono, String estado, String ciudad,
                                  String codigoPais, Integer idDistribuidor) {

    public static VistaClienteResumen de(Cliente c) {
        return new VistaClienteResumen(c.getId(), c.getTipoDocumento().name(), c.getNumeroDocumento(),
                c.getNombres(), c.getApellidos(), c.getCorreo(), c.getTelefono(), c.getEstado().name(),
                c.getDireccion().getCiudad(), c.getDireccion().getCodigoPais(), c.getIdDistribuidor());
    }
}
