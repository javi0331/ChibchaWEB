package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;

public record VistaClienteCartera(Integer id, String nombre, String numeroDocumento, String correo, String estado,
                                  Integer dominiosActivos) {

    public static VistaClienteCartera de(Cliente cliente) {
        int activos = (int) cliente.getSitiosWeb().stream()
                .flatMap(sitio -> sitio.getDominios().stream())
                .filter(dominio -> dominio.estaActivo())
                .count();
        return new VistaClienteCartera(cliente.getId(), cliente.obtenerNombreCompleto(), cliente.getNumeroDocumento(),
                cliente.getCorreo(), cliente.getEstado().name(), activos);
    }
}
