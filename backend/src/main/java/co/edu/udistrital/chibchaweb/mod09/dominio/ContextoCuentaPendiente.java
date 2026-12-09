package co.edu.udistrital.chibchaweb.mod09.dominio;

import java.util.Optional;

public final class ContextoCuentaPendiente implements AutoCloseable {

    private static final ThreadLocal<ContextoCuentaPendiente> ACTUAL = new ThreadLocal<>();

    private final CredencialCuenta credencial;

    private ContextoCuentaPendiente(CredencialCuenta credencial) {
        this.credencial = credencial;
    }

    public static ContextoCuentaPendiente abrir(CredencialCuenta credencial) {
        if (credencial == null) {
            throw new IllegalArgumentException("El contexto de cuenta pendiente necesita credencial.");
        }
        ContextoCuentaPendiente contexto = new ContextoCuentaPendiente(credencial);
        ACTUAL.set(contexto);
        return contexto;
    }

    public static Optional<ContextoCuentaPendiente> actual() {
        return Optional.ofNullable(ACTUAL.get());
    }

    public CredencialCuenta getCredencial() {
        return credencial;
    }

    @Override
    public void close() {
        ACTUAL.remove();
    }
}
