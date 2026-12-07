package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dominio;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import java.util.List;

public record VistaDetalleCliente(VistaPerfilCliente perfil, String fechaRegistro, Integer idDistribuidor,
                                  List<VistaSitioDetallado> sitiosWeb) {

    public record VistaDominio(Integer id, String nombre, String estado, String fechaRegistro,
                               String fechaVencimiento) {

        static VistaDominio de(Dominio dominio) {
            return new VistaDominio(dominio.getId(), dominio.getNombre(), dominio.getEstado().name(),
                    dominio.getFechaRegistro().toString(), dominio.getFechaVencimiento().toString());
        }
    }

    public record VistaSitioDetallado(VistaSitioWeb sitio, List<VistaDominio> dominios) {

        static VistaSitioDetallado de(SitioWeb sitio) {
            return new VistaSitioDetallado(VistaSitioWeb.de(sitio),
                    sitio.getDominios().stream().map(VistaDominio::de).toList());
        }
    }

    public static VistaDetalleCliente de(Cliente cliente, boolean incluirTarjetas) {
        VistaPerfilCliente perfil = VistaPerfilCliente.de(cliente);
        if (!incluirTarjetas) {
            perfil = new VistaPerfilCliente(perfil.id(), perfil.tipoDocumento(), perfil.numeroDocumento(),
                    perfil.nombres(), perfil.apellidos(), perfil.correo(), perfil.telefono(), perfil.estado(),
                    perfil.direccion(), List.of());
        }
        return new VistaDetalleCliente(perfil, cliente.getFechaRegistro().toString(), cliente.getIdDistribuidor(),
                cliente.getSitiosWeb().stream().map(VistaSitioDetallado::de).toList());
    }
}
