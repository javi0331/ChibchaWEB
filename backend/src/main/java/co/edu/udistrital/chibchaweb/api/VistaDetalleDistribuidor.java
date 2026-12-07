package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import java.util.List;

public record VistaDetalleDistribuidor(VistaDistribuidor distribuidor, List<VistaClienteCartera> cartera) {

    public record VistaClienteCartera(VistaClienteResumen cliente,
                                      List<VistaDetalleCliente.VistaSitioDetallado> sitiosWeb) {

        static VistaClienteCartera de(Cliente cliente) {
            return new VistaClienteCartera(VistaClienteResumen.de(cliente),
                    cliente.getSitiosWeb().stream().map(VistaDetalleCliente.VistaSitioDetallado::de).toList());
        }
    }

    public static VistaDetalleDistribuidor de(Distribuidor distribuidor) {
        return new VistaDetalleDistribuidor(VistaDistribuidor.detalle(distribuidor),
                distribuidor.getCartera().stream().map(VistaClienteCartera::de).toList());
    }
}
