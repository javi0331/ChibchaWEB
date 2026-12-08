package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.persistencia.ExcepcionConfiguracionCifrado;
import co.edu.udistrital.chibchaweb.mod05.integracion.ExcepcionPasarelaRegistrador;
import co.edu.udistrital.chibchaweb.mod08.externo.ExportacionSistemaLegado;
import co.edu.udistrital.chibchaweb.mod09.dominio.BaseDatosNoDisponible;
import co.edu.udistrital.chibchaweb.mod09.dominio.OperacionPendienteSincronizacion;
import co.edu.udistrital.chibchaweb.mod09.servicio.ExcepcionAutenticacion;
import java.util.NoSuchElementException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger REGISTRO = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(ExcepcionAutenticacion.class)
    public ResponseEntity<RespuestaError> autenticacion(ExcepcionAutenticacion e) {
        return responder(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RespuestaError> validacion(MethodArgumentNotValidException e) {
        String mensaje = e.getBindingResult().getAllErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst()
                .orElse("Los datos enviados no son válidos.");
        return responder(HttpStatus.BAD_REQUEST, mensaje);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<RespuestaError> validacionParametros(HandlerMethodValidationException e) {
        String mensaje = e.getAllErrors().stream()
                .map(error -> error.getDefaultMessage())
                .findFirst()
                .orElse("Los datos enviados no son válidos.");
        return responder(HttpStatus.BAD_REQUEST, mensaje);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RespuestaError> cuerpoIlegible(HttpMessageNotReadableException e) {
        return responder(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es un JSON válido o tiene valores no permitidos.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<RespuestaError> estadoHttp(ResponseStatusException e) {
        return responder(HttpStatus.valueOf(e.getStatusCode().value()), e.getReason());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<RespuestaError> argumentoInvalido(IllegalArgumentException e) {
        return responder(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(ExportacionSistemaLegado.ArchivoLegadoInvalido.class)
    public ResponseEntity<RespuestaError> archivoLegadoInvalido(ExportacionSistemaLegado.ArchivoLegadoInvalido e) {
        return responder(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<RespuestaError> archivoDemasiadoGrande(org.springframework.web.multipart.MaxUploadSizeExceededException e) {
        return responder(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera el tamaño máximo permitido.");
    }

    @ExceptionHandler(ExcepcionConfiguracionCifrado.class)
    public ResponseEntity<RespuestaError> configuracion(ExcepcionConfiguracionCifrado e) {
        REGISTRO.error("Error de configuracion del cifrado: {}", e.getMessage());
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo completar la operacion");
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<RespuestaError> estadoInvalido(IllegalStateException e) {
        return responder(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<RespuestaError> integridad(DataIntegrityViolationException e) {
        return responder(HttpStatus.CONFLICT, "Ya existe un registro con esos datos.");
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<RespuestaError> noEncontrado(NoSuchElementException e) {
        return responder(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ExcepcionPasarelaRegistrador.class)
    public ResponseEntity<RespuestaError> pasarela(ExcepcionPasarelaRegistrador e) {
        return responder(HttpStatus.BAD_GATEWAY, e.getMessage());
    }

    @ExceptionHandler(OperacionPendienteSincronizacion.class)
    public ResponseEntity<RespuestaOperacionPendiente> operacionPendiente(OperacionPendienteSincronizacion e) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(RespuestaOperacionPendiente.de(e.getIdOperacion()));
    }

    @ExceptionHandler(BaseDatosNoDisponible.class)
    public ResponseEntity<RespuestaError> baseNoDisponible(BaseDatosNoDisponible e) {
        return responder(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    public ResponseEntity<RespuestaError> noDisponible(UnsupportedOperationException e) {
        return responder(HttpStatus.NOT_IMPLEMENTED, e.getMessage());
    }

    private ResponseEntity<RespuestaError> responder(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(new RespuestaError(mensaje));
    }
}
