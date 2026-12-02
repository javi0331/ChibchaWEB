package co.edu.udistrital.chibchaweb.mod09.servicio;

import co.edu.udistrital.chibchaweb.mod09.dominio.CuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioRol;
import co.edu.udistrital.chibchaweb.mod09.dominio.Rol;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.repositorio.FuncionHash;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicioControlAccesoImpl implements ServicioControlAcceso {

    public static final int LARGO_MINIMO_CONTRASENIA = 10;
    public static final int LARGO_MAXIMO_CONTRASENIA = 128;

    private final RepositorioCuentaUsuario repositorioCuenta;
    private final RepositorioRol repositorioRol;
    private final FuncionHash funcionHash;

    public ServicioControlAccesoImpl(RepositorioCuentaUsuario repositorioCuenta, RepositorioRol repositorioRol,
                                     FuncionHash funcionHash) {
        this.repositorioCuenta = repositorioCuenta;
        this.repositorioRol = repositorioRol;
        this.funcionHash = funcionHash;
    }

    @Override
    @Transactional
    public CuentaUsuario crearCuenta(Integer idTitular, TipoTitular tipoTitular, String nombreUsuario,
                                     String contrasenia, String nombreRol) {
        if (idTitular == null || tipoTitular == null) {
            throw new IllegalArgumentException("La cuenta necesita un titular.");
        }
        if (nombreUsuario == null || nombreUsuario.isBlank()) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio.");
        }
        validarContrasenia(contrasenia);
        Rol rol = repositorioRol.buscarPorNombre(nombreRol)
                .orElseThrow(() -> new IllegalArgumentException("El rol indicado no existe."));
        String usuario = nombreUsuario.trim();
        if (repositorioCuenta.buscarPorNombreUsuario(usuario).isPresent()) {
            throw new IllegalStateException("Ya existe una cuenta con ese correo.");
        }
        if (repositorioCuenta.buscarPorTitular(idTitular, tipoTitular).isPresent()) {
            throw new IllegalStateException("El titular ya tiene una cuenta.");
        }
        String sal = funcionHash.generarSal();
        String hash = funcionHash.calcular(contrasenia, sal);
        return repositorioCuenta.guardar(new CuentaUsuario(usuario, hash, sal, idTitular, tipoTitular, rol));
    }

    @Override
    @Transactional
    public void desactivarCuenta(Integer idTitular, TipoTitular tipoTitular) {
        repositorioCuenta.buscarPorTitular(idTitular, tipoTitular).ifPresent(cuenta -> {
            cuenta.desactivar();
            repositorioCuenta.actualizar(cuenta);
        });
    }

    private static void validarContrasenia(String contrasenia) {
        if (contrasenia == null || contrasenia.length() < LARGO_MINIMO_CONTRASENIA
                || contrasenia.length() > LARGO_MAXIMO_CONTRASENIA) {
            throw new IllegalArgumentException("La contraseña debe tener entre " + LARGO_MINIMO_CONTRASENIA
                    + " y " + LARGO_MAXIMO_CONTRASENIA + " caracteres.");
        }
        boolean mayuscula = contrasenia.chars().anyMatch(Character::isUpperCase);
        boolean minuscula = contrasenia.chars().anyMatch(Character::isLowerCase);
        boolean digito = contrasenia.chars().anyMatch(Character::isDigit);
        if (!mayuscula || !minuscula || !digito) {
            throw new IllegalArgumentException("La contraseña debe combinar mayúsculas, minúsculas y números.");
        }
    }
}
