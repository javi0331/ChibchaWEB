package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod08.servicio.ServicioMigracion;
import co.edu.udistrital.chibchaweb.mod08.servicio.ServicioMigracion.ResultadoCarga;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/migracion/lotes")
public class ControladorMigracion {

    private final ServicioMigracion servicioMigracion;
    private final TransactionTemplate transaccion;

    public ControladorMigracion(ServicioMigracion servicioMigracion, TransactionTemplate transaccion) {
        this.servicioMigracion = servicioMigracion;
        this.transaccion = transaccion;
    }

    @RequierePermiso(CodigosPermiso.CARGAR_MIGRACION)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaCargaMigracion cargar(@Valid @RequestBody DatosCargaMigracion datos) {
        ResultadoCarga resultado = servicioMigracion.cargarConRechazos(datos.nombreArchivo());
        return RespuestaCargaMigracion.de(vistaLote(resultado.lote().getId()), resultado.rechazadas());
    }

    @RequierePermiso(CodigosPermiso.VALIDAR_MIGRACION)
    @PostMapping("/{idLote}/validacion")
    public VistaLoteMigracion validar(@PathVariable Integer idLote) {
        servicioMigracion.validar(idLote);
        return vistaLote(idLote);
    }

    @RequierePermiso(CodigosPermiso.CONSOLIDAR_MIGRACION)
    @PostMapping("/{idLote}/consolidacion")
    public VistaLoteMigracion consolidar(@PathVariable Integer idLote) {
        servicioMigracion.consolidar(idLote);
        return vistaLote(idLote);
    }

    @RequierePermiso({CodigosPermiso.CARGAR_MIGRACION, CodigosPermiso.VALIDAR_MIGRACION,
            CodigosPermiso.CONSOLIDAR_MIGRACION})
    @GetMapping("/{idLote}")
    public VistaLoteMigracion consultar(@PathVariable Integer idLote) {
        return vistaLote(idLote);
    }

    @RequierePermiso({CodigosPermiso.CARGAR_MIGRACION, CodigosPermiso.VALIDAR_MIGRACION,
            CodigosPermiso.CONSOLIDAR_MIGRACION})
    @GetMapping("/{idLote}/inconsistencias")
    public List<VistaRegistroLegado> inconsistencias(@PathVariable Integer idLote) {
        return transaccion.execute(estado -> servicioMigracion.obtenerInconsistencias(idLote).stream()
                .map(VistaRegistroLegado::de).toList());
    }

    private VistaLoteMigracion vistaLote(Integer idLote) {
        return transaccion.execute(estado -> VistaLoteMigracion.de(servicioMigracion.consultarLote(idLote)));
    }
}
