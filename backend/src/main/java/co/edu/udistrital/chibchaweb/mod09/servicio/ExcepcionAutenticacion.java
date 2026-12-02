package co.edu.udistrital.chibchaweb.mod09.servicio;

public class ExcepcionAutenticacion extends RuntimeException {

    public static final String CREDENCIALES_INCORRECTAS = "Correo o contraseña incorrectos.";
    public static final String SESION_INVALIDA = "La sesión no existe o ya venció. Inicia sesión de nuevo.";

    public static final String ENLACE_INVALIDO = "El enlace es inválido o venció. Solicita uno nuevo.";

    public ExcepcionAutenticacion(String mensaje) {
        super(mensaje);
    }
}
