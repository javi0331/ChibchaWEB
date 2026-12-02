package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/distribuidores")
public class ControladorDistribuidor {

    private static final String ROL_DISTRIBUIDOR = "DISTRIBUIDOR";

    private final ServicioDistribuidor servicioDistribuidor;
    private final ServicioControlAcceso servicioControlAcceso;
    private final TransactionTemplate transaccion;

    public ControladorDistribuidor(ServicioDistribuidor servicioDistribuidor,
                                   ServicioControlAcceso servicioControlAcceso, TransactionTemplate transaccion) {
        this.transaccion = transaccion;
        this.servicioDistribuidor = servicioDistribuidor;
        this.servicioControlAcceso = servicioControlAcceso;
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_DISTRIBUIDORES)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public RespuestaCreacionDistribuidor crear(@Valid @RequestBody DatosDistribuidor datos) {
        DatosRegistroCliente.DatosDireccion d = datos.direccion();
        MedioPago medioPago = datos.tarjeta() == null ? null
                : ControladorCliente.tarjeta(franquicia(datos.tarjeta()), datos.tarjeta());
        Distribuidor distribuidor = servicioDistribuidor.crear(new Distribuidor(datos.nit().trim(),
                datos.razonSocial().trim(), datos.nombreContacto().trim(), datos.correo().trim(), datos.telefono(),
                new Direccion(d.lineaDireccion(), d.ciudad(), d.region(), d.codigoPostal(), d.codigoPais()),
                datos.beneficiarioCheque().trim(), medioPago));
        servicioControlAcceso.crearCuenta(distribuidor.getId(), TipoTitular.CONTRATANTE, distribuidor.getCorreo(),
                datos.contrasenia(), ROL_DISTRIBUIDOR);
        return RespuestaCreacionDistribuidor.de(distribuidor, distribuidor.getCorreo(), ROL_DISTRIBUIDOR);
    }

    private static String franquicia(DatosRegistroCliente.DatosTarjeta tarjeta) {
        return tarjeta.franquicia().trim().toUpperCase();
    }

    @RequierePermiso(CodigosPermiso.ASOCIAR_CLIENTES)
    @PostMapping("/{id}/clientes")
    public VistaDistribuidor asociarCliente(@PathVariable Integer id, @Valid @RequestBody DatosAsociacionCliente datos) {
        servicioDistribuidor.asociarCliente(id, datos.idCliente());
        return transaccion.execute(estado -> VistaDistribuidor.detalle(
                servicioDistribuidor.buscarPorId(id).orElseThrow(
                        () -> new NoSuchElementException("El distribuidor no existe."))));
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_DISTRIBUIDORES)
    @PostMapping("/{id}/reclasificacion")
    public RespuestaReclasificacion reclasificar(@PathVariable Integer id) {
        Boolean cambio = servicioDistribuidor.reclasificar(id, FechaHora.ahora().getFecha());
        return transaccion.execute(estado -> new RespuestaReclasificacion(cambio, VistaDistribuidor.detalle(
                servicioDistribuidor.buscarPorId(id).orElseThrow(
                        () -> new NoSuchElementException("El distribuidor no existe.")))));
    }
}
