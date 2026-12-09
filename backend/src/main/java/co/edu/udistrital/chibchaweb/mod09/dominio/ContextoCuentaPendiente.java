package co.edu.udistrital.chibchaweb.mod09.dominio;

import java.util.Optional;

public final class ContextoCuentaPendiente implements AutoCloseable {

    private static final ThreadLocal<ContextoCuentaPendiente> ACTUAL = new ThreadLocal<>();

    private final CredencialCuenta credencial;
    private final String nombreRol;

    private ContextoCuentaPendiente(CredencialCuenta credencial, String nombreRol) {
        this.credencial = credencial;
        this.nombreRol = nombreRol;
    }

    public static ContextoCuentaPendiente abrir(CredencialCuenta credencial, String nombreRol) {
        if (credencial == null || nombreRol == null || nombreRol.isBlank()) {
            throw new IllegalArgumentException("El contexto de cuenta pendiente necesita credencial y rol.");
        }
        ContextoCuentaPendiente contexto = new ContextoCuentaPendiente(credencial, nombreRol);
        ACTUAL.set(contexto);
        return contexto;
    }

    public static Optional<ContextoCuentaPendiente> actual() {
        return Optional.ofNullable(ACTUAL.get());
    }

    public CredencialCuenta getCredencial() {
        return credencial;
    }

    public String getNombreRol() {
        return nombreRol;
    }

    @Override
    public void close() {
        ACTUAL.remove();
    }
}
