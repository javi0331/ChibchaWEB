package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import java.util.List;

public record VistaDistribuidor(Integer id, String nit, String razonSocial, String nombreContacto, String correo,
                                String telefono, String ciudad, String codigoPais, String beneficiarioCheque,
                                String estado, String categoria, String fechaVigenciaCategoria,
                                Integer totalClientes, Integer totalDominiosActivos,
                                List<VistaClienteCartera> cartera) {

    public static VistaDistribuidor resumen(Distribuidor distribuidor) {
        return de(distribuidor, null, null, null);
    }

    public static VistaDistribuidor detalle(Distribuidor distribuidor) {
        return de(distribuidor, distribuidor.getCartera().size(), distribuidor.getTotalDominiosActivos(),
                distribuidor.getCartera().stream().map(VistaClienteCartera::de).toList());
    }

    private static VistaDistribuidor de(Distribuidor d, Integer totalClientes, Integer totalDominiosActivos,
                                         List<VistaClienteCartera> cartera) {
        return new VistaDistribuidor(d.getId(), d.getNumeroDocumento(), d.getRazonSocial(), d.getNombreContacto(),
                d.getCorreo(), d.getTelefono(), d.getDireccion().getCiudad(), d.getDireccion().getCodigoPais(),
                d.getBeneficiarioCheque(), d.getEstado().name(), d.getCategoria().name(),
                d.getFechaVigenciaCategoria().toString(), totalClientes, totalDominiosActivos, cartera);
    }
}
