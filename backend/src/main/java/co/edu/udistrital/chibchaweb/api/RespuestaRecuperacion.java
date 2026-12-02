package co.edu.udistrital.chibchaweb.api;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RespuestaRecuperacion(String mensaje, String enlace) {

    public static final String MENSAJE_GENERICO =
            "Si el correo corresponde a una cuenta, se generó un enlace para restablecer la contraseña.";
}
