package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.PaqueteHosting;
import co.edu.udistrital.chibchaweb.mod01.dominio.PlanPago;
import java.math.BigDecimal;
import java.util.List;

public record VistaCatalogo(List<VistaPaquete> paquetes, List<VistaPlan> planes) {

    public record VistaPlan(Integer id, String nombre, Integer mesesPeriodo) {
    }

    public record VistaTarifa(Integer idPlan, BigDecimal monto, String moneda) {
    }

    public record VistaPaquete(Integer id, String nombre, String descripcion, List<VistaTarifa> tarifas) {
    }

    public static VistaCatalogo de(List<PaqueteHosting> paquetes, List<PlanPago> planes) {
        List<VistaPaquete> vistaPaquetes = paquetes.stream().map(paquete -> new VistaPaquete(paquete.getId(),
                paquete.getNombre(), paquete.getDescripcion(), planes.stream()
                .flatMap(plan -> paquete.obtenerTarifa(plan).stream()
                        .map(tarifa -> new VistaTarifa(plan.getId(), tarifa.getValor().getMonto(),
                                tarifa.getValor().getCodigoMoneda())))
                .toList())).toList();
        return new VistaCatalogo(vistaPaquetes,
                planes.stream().map(plan -> new VistaPlan(plan.getId(), plan.getNombre(), plan.getMesesPeriodo())).toList());
    }
}
