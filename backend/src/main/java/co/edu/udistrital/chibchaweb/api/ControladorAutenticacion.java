package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.Sesion;
import co.edu.udistrital.chibchaweb.mod09.servicio.ExcepcionAutenticacion;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioAutenticacion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class ControladorAutenticacion {

    private final ServicioAutenticacion servicioAutenticacion;
    private final ResolutorTitular resolutorTitular;
    private final LimitadorPeticiones limitador;

    public ControladorAutenticacion(ServicioAutenticacion servicioAutenticacion, ResolutorTitular resolutorTitular,
                                    LimitadorPeticiones limitador) {
        this.servicioAutenticacion = servicioAutenticacion;
        this.resolutorTitular = resolutorTitular;
        this.limitador = limitador;
    }

    @Publico
    @PostMapping("/login")
    public RespuestaSesion iniciarSesion(@Valid @RequestBody DatosInicioSesion datos, HttpServletRequest peticion) {
        limitador.exigirLogin(peticion, datos.correo());
        Sesion sesion = limitador.conPermisoHash(() -> servicioAutenticacion.autenticar(datos.correo(), datos.contrasenia()))
                .orElseThrow(() -> new ExcepcionAutenticacion(ExcepcionAutenticacion.CREDENCIALES_INCORRECTAS));
        CuentaUsuario cuenta = servicioAutenticacion.consultarSesion(sesion.getIdentificador())
                .orElseThrow(() -> new ExcepcionAutenticacion(ExcepcionAutenticacion.SESION_INVALIDA));
        return RespuestaSesion.de(sesion.getIdentificador(), cuenta, resolutorTitular.datos(cuenta),
                sesion.getVencimiento());
    }

    @Publico
    @PostMapping("/recuperacion")
    public RespuestaRecuperacion solicitarRecuperacion(@Valid @RequestBody DatosSolicitudRecuperacion datos,
                                                     HttpServletRequest peticion) {
        limitador.exigirRecuperacion(peticion, datos.nombreUsuario());
        String enlace = servicioAutenticacion.solicitarRecuperacion(datos.nombreUsuario()).orElse(null);
        return new RespuestaRecuperacion(RespuestaRecuperacion.MENSAJE_GENERICO, enlace);
    }

    @Publico
    @PostMapping("/restablecer")
    public ResponseEntity<Void> restablecerContrasenia(@Valid @RequestBody DatosRestablecimiento datos,
                                                      HttpServletRequest peticion) {
        limitador.exigirRestablecer(peticion);
        limitador.conPermisoHash(() -> {
            servicioAutenticacion.restablecerContrasenia(datos.token(), datos.nuevaContrasenia());
            return Boolean.TRUE;
        });
        return ResponseEntity.noContent().build();
    }

    @SoloSesion
    @PostMapping("/logout")
    public ResponseEntity<Void> cerrarSesion(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String identificador) {
        servicioAutenticacion.cerrarSesion(identificador);
        return ResponseEntity.noContent().build();
    }

    @SoloSesion
    @GetMapping("/sesion")
    public RespuestaSesion consultarSesion(@RequestAttribute(FiltroSesion.ATRIBUTO_SESION) String identificador,
                                           @RequestAttribute(FiltroSesion.ATRIBUTO_CUENTA) CuentaUsuario cuenta) {
        return RespuestaSesion.de(identificador, cuenta, resolutorTitular.datos(cuenta), null);
    }
}
