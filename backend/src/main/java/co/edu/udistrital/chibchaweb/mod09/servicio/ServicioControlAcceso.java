package co.edu.udistrital.chibchaweb.mod09.servicio;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;

public interface ServicioControlAcceso {

    CuentaUsuario crearCuenta(Integer idTitular, TipoTitular tipoTitular, String nombreUsuario, String contrasenia,
                              String nombreRol);

    void desactivarCuenta(Integer idTitular, TipoTitular tipoTitular);
}
