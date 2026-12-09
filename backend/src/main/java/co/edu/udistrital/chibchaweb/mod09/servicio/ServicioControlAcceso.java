package co.edu.udistrital.chibchaweb.mod09.servicio;

import co.edu.udistrital.chibchaweb.mod09.dominio.CredencialCuenta;
import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;

public interface ServicioControlAcceso {

    CuentaUsuario crearCuenta(Integer idTitular, TipoTitular tipoTitular, String nombreUsuario, String contrasenia,
                              String nombreRol);

    CredencialCuenta prepararCredencial(String contrasenia);

    CuentaUsuario crearCuenta(Integer idTitular, TipoTitular tipoTitular, String nombreUsuario,
                              CredencialCuenta credencial, String nombreRol);

    void desactivarCuenta(Integer idTitular, TipoTitular tipoTitular);
}
