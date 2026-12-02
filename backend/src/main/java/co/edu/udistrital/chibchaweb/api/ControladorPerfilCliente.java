package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioAutenticacion;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/clientes/mi-perfil")
public class ControladorPerfilCliente {

    private final ServicioCliente servicioCliente;
    private final ServicioAutenticacion servicioAutenticacion;
    private final TransactionTemplate transaccion;

    public ControladorPerfilCliente(ServicioCliente servicioCliente, ServicioAutenticacion servicioAutenticacion,
                                    TransactionTemplate transaccion) {
        this.servicioCliente = servicioCliente;
        this.servicioAutenticacion = servicioAutenticacion;
        this.transaccion = transaccion;
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_PERFIL_PROPIO)
    @GetMapping
    public VistaPerfilCliente consultar(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta) {
        Integer idCliente = idCliente(cuenta);
        return transaccion.execute(estado -> VistaPerfilCliente.de(cargar(idCliente)));
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_PERFIL_PROPIO)
    @PutMapping("/datos")
    public VistaPerfilCliente actualizarDatos(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                              @Valid @RequestBody DatosPerfilCliente datos) {
        Integer idCliente = idCliente(cuenta);
        return transaccion.execute(estado -> {
            Cliente cliente = cargar(idCliente);
            cliente.actualizarNombres(datos.nombres().trim(), datos.apellidos() == null ? "" : datos.apellidos().trim());
            cliente.actualizarContacto(cliente.getCorreo(), datos.telefono());
            return VistaPerfilCliente.de(servicioCliente.actualizar(cliente));
        });
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_PERFIL_PROPIO)
    @PutMapping("/direccion")
    public VistaPerfilCliente actualizarDireccion(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                                  @Valid @RequestBody DatosRegistroCliente.DatosDireccion datos) {
        Integer idCliente = idCliente(cuenta);
        return transaccion.execute(estado -> {
            Cliente cliente = cargar(idCliente);
            cliente.cambiarDireccion(new Direccion(datos.lineaDireccion(), datos.ciudad(), datos.region(),
                    datos.codigoPostal(), datos.codigoPais()));
            return VistaPerfilCliente.de(servicioCliente.actualizar(cliente));
        });
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_PERFIL_PROPIO)
    @PostMapping("/tarjetas")
    @ResponseStatus(HttpStatus.CREATED)
    public VistaPerfilCliente agregarTarjeta(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                             @NotNull(message = "Registra los datos de la tarjeta.") @Valid
                                             @RequestBody DatosRegistroCliente.DatosTarjeta datos) {
        Integer idCliente = idCliente(cuenta);
        servicioCliente.agregarMedioPago(idCliente, ControladorCliente.tarjeta(datos.franquicia().trim().toUpperCase(), datos));
        return consultar(cuenta);
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_PERFIL_PROPIO)
    @DeleteMapping("/tarjetas/{idTarjeta}")
    public VistaPerfilCliente retirarTarjeta(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                             @PathVariable Integer idTarjeta) {
        servicioCliente.retirarMedioPago(idCliente(cuenta), idTarjeta);
        return consultar(cuenta);
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_PERFIL_PROPIO)
    @DeleteMapping
    public ResponseEntity<Void> darDeBaja(@RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta,
                                          @RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String sesion) {
        Integer idCliente = idCliente(cuenta);
        servicioCliente.darDeBaja(idCliente);
        servicioAutenticacion.cerrarSesion(sesion);
        return ResponseEntity.noContent().build();
    }

    private Cliente cargar(Integer idCliente) {
        return servicioCliente.buscarPorId(idCliente)
                .orElseThrow(() -> new NoSuchElementException("El cliente no existe."));
    }

    private static Integer idCliente(CuentaUsuario cuenta) {
        if (cuenta.getTipoTitular() != TipoTitular.CONTRATANTE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo un cliente puede gestionar su perfil.");
        }
        return cuenta.getIdTitular();
    }
}
