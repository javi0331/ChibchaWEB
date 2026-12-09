package co.edu.udistrital.chibchaweb.mod09.dominio;

public record CredencialCuenta(String hash, String sal) {

    public CredencialCuenta {
        if (hash == null || hash.isBlank() || sal == null || sal.isBlank()) {
            throw new IllegalArgumentException("La credencial necesita hash y sal.");
        }
    }

    @Override
    public String toString() {
        return "CredencialCuenta[protegida]";
    }
}
