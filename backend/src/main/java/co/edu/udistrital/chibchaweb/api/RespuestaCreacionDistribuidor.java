package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;

public record RespuestaCreacionDistribuidor(Integer id, String nit, String razonSocial, String nombreContacto,
                                            String correo, String telefono, String categoria, String estado,
                                            String nombreUsuario, String rol) {

    public static RespuestaCreacionDistribuidor de(Distribuidor distribuidor, String nombreUsuario, String rol) {
        return new RespuestaCreacionDistribuidor(distribuidor.getId(), distribuidor.getNumeroDocumento(),
                distribuidor.getRazonSocial(), distribuidor.getNombreContacto(), distribuidor.getCorreo(),
                distribuidor.getTelefono(), distribuidor.getCategoria().name(), distribuidor.getEstado().name(),
                nombreUsuario, rol);
    }
}
