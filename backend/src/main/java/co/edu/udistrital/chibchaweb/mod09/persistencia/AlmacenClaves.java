package co.edu.udistrital.chibchaweb.mod09.persistencia;

public interface AlmacenClaves {

    String ID_CLAVE_INTEGRIDAD = "contingencia-integridad";

    String obtenerClave(String idClave);
}
