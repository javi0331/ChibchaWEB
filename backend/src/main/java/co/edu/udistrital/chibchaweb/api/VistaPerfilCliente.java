package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaDiners;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaMastercard;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import java.util.List;

public record VistaPerfilCliente(Integer id, String tipoDocumento, String numeroDocumento, String nombres,
                                 String apellidos, String correo, String telefono, String estado,
                                 VistaDireccion direccion, List<VistaTarjeta> tarjetas) {

    public record VistaDireccion(String lineaDireccion, String ciudad, String region, String codigoPostal,
                                 String codigoPais) {
    }

    public record VistaTarjeta(Integer id, String franquicia, String numero, String nombreTitular,
                               Integer mesVencimiento, Integer anioVencimiento) {
    }

    public static VistaPerfilCliente de(Cliente cliente) {
        Direccion d = cliente.getDireccion();
        return new VistaPerfilCliente(cliente.getId(), cliente.getTipoDocumento().name(),
                cliente.getNumeroDocumento(), cliente.getNombres(), cliente.getApellidos(), cliente.getCorreo(),
                cliente.getTelefono(), cliente.getEstado().name(),
                new VistaDireccion(d.getLineaDireccion(), d.getCiudad(), d.getRegion(), d.getCodigoPostal(),
                        d.getCodigoPais()),
                cliente.getMediosPago().stream().filter(m -> m instanceof TarjetaCredito)
                        .map(m -> tarjeta((TarjetaCredito) m)).toList());
    }

    private static VistaTarjeta tarjeta(TarjetaCredito t) {
        return new VistaTarjeta(t.getId(), franquicia(t), t.obtenerNumeroEnmascarado(), t.getNombreTitular(),
                t.getMesVencimiento(), t.getAnioVencimiento());
    }

    private static String franquicia(MedioPago medio) {
        if (medio instanceof TarjetaVisa) {
            return "VISA";
        }
        if (medio instanceof TarjetaMastercard) {
            return "MASTERCARD";
        }
        if (medio instanceof TarjetaDiners) {
            return "DINERS";
        }
        return "OTRA";
    }
}
