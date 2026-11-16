package co.edu.udistrital.chibchaweb.mod09.servicio;

public class ExcepcionAutenticacion extends RuntimeException {

    public static final String CREDENCIALES_INCORRECTAS = "Correo o contraseña incorrectos.";
    public static final String CUENTA_BLOQUEADA = "Cuenta bloqueada por 5 intentos fallidos seguidos. Comunícate con ChibchaWEB para desbloquearla.";
    public static final String CUENTA_INACTIVA = "La cuenta está inactiva. Comunícate con ChibchaWEB.";
    public static final String SESION_INVALIDA = "La sesión no existe o ya venció. Inicia sesión de nuevo.";

    public ExcepcionAutenticacion(String mensaje) {
        super(mensaje);
    }
}
