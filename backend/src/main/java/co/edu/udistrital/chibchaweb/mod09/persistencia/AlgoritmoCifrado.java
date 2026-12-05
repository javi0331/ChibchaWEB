package co.edu.udistrital.chibchaweb.mod09.persistencia;

public interface AlgoritmoCifrado {

    String obtenerNombre();

    String cifrar(String textoPlano, String clave);

    String descifrar(String textoCifrado, String clave);
}
