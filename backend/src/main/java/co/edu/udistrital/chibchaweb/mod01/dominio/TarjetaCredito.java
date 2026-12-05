package co.edu.udistrital.chibchaweb.mod01.dominio;

public abstract class TarjetaCredito extends MedioPago {

    private String numero;

    private String nombreTitular;

    private Integer mesVencimiento;

    private Integer anioVencimiento;

    protected TarjetaCredito() {
    }

    protected TarjetaCredito(String numero, String nombreTitular, Integer mesVencimiento, Integer anioVencimiento) {
        this.numero = numero;
        this.nombreTitular = nombreTitular;
        this.mesVencimiento = mesVencimiento;
        this.anioVencimiento = anioVencimiento;
    }

    @Override
    public final Boolean esValido() {
        return esPrefijoValido()
                && esLongitudValida()
                && esDigitoControlValido()
                && esFechaVencimientoValida()
                && tieneTitular();
    }

    protected abstract Boolean esPrefijoValido();

    protected abstract Boolean esLongitudValida();

    protected Boolean esDigitoControlValido() {
        if (!tieneSoloDigitos()) {
            return false;
        }
        int suma = 0;
        boolean duplicar = false;
        for (int i = numero.length() - 1; i >= 0; i--) {
            int digito = numero.charAt(i) - '0';
            if (duplicar) {
                digito *= 2;
                if (digito > 9) {
                    digito -= 9;
                }
            }
            suma += digito;
            duplicar = !duplicar;
        }
        return suma % 10 == 0;
    }

    protected Boolean esFechaVencimientoValida() {
        if (mesVencimiento == null || anioVencimiento == null || mesVencimiento < 1 || mesVencimiento > 12) {
            return false;
        }
        Fecha hoy = FechaHora.ahora().getFecha();
        if (!anioVencimiento.equals(hoy.getAnio())) {
            return anioVencimiento > hoy.getAnio();
        }
        return mesVencimiento >= hoy.getMes();
    }

    protected Boolean tieneTitular() {
        return nombreTitular != null && !nombreTitular.isBlank();
    }

    public String obtenerNumeroEnmascarado() {
        if (!tieneSoloDigitos() || numero.length() < 4) {
            return "****";
        }
        return "**** " + numero.substring(numero.length() - 4);
    }

    public String obtenerNumeroCompleto() {
        return numero;
    }

    protected Boolean tieneSoloDigitos() {
        if (numero == null || numero.isEmpty()) {
            return false;
        }
        for (int i = 0; i < numero.length(); i++) {
            char c = numero.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    protected Integer prefijoComoEntero(int cantidad) {
        if (!tieneSoloDigitos() || numero.length() < cantidad) {
            return -1;
        }
        return Integer.parseInt(numero.substring(0, cantidad));
    }

    protected Integer longitudNumero() {
        return numero == null ? 0 : numero.length();
    }

    public String getNombreTitular() {
        return nombreTitular;
    }

    public Integer getMesVencimiento() {
        return mesVencimiento;
    }

    public Integer getAnioVencimiento() {
        return anioVencimiento;
    }
}
