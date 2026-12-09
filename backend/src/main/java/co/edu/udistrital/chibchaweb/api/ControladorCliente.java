package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaDiners;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaMastercard;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.servicio.ServicioCliente;
import co.edu.udistrital.chibchaweb.mod09.dominio.ContextoCuentaPendiente;
import co.edu.udistrital.chibchaweb.mod09.dominio.CredencialCuenta;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clientes")
public class ControladorCliente {

    private static final String ROL_CLIENTE = "CLIENTE";

    private final ServicioCliente servicioCliente;
    private final ServicioControlAcceso servicioControlAcceso;
    private final LimitadorPeticiones limitador;

    public ControladorCliente(ServicioCliente servicioCliente, ServicioControlAcceso servicioControlAcceso,
                              LimitadorPeticiones limitador) {
        this.servicioCliente = servicioCliente;
        this.servicioControlAcceso = servicioControlAcceso;
        this.limitador = limitador;
    }

    @Publico
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public RespuestaRegistroCliente registrar(@Valid @RequestBody DatosRegistroCliente datos, HttpServletRequest peticion) {
        limitador.exigirRegistro(peticion);
        String franquicia = datos.tarjeta().franquicia().trim().toUpperCase();
        String correo = datos.correo().trim();
        CredencialCuenta credencial = servicioControlAcceso.prepararCredencial(datos.contrasenia());
        try (ContextoCuentaPendiente contexto = ContextoCuentaPendiente.abrir(credencial, ROL_CLIENTE)) {
            Cliente cliente = servicioCliente.crear(new Cliente(datos.tipoDocumento(), datos.numeroDocumento().trim(),
                    datos.nombres().trim(), datos.apellidos() == null ? "" : datos.apellidos().trim(), correo,
                    datos.telefono(), direccion(datos.direccion()), tarjeta(franquicia, datos.tarjeta()),
                    new AutorizacionTratamientoDatos(datos.autorizacion().versionPolitica(), FechaHora.ahora())));
            servicioControlAcceso.crearCuenta(cliente.getId(), TipoTitular.CONTRATANTE, correo, credencial, ROL_CLIENTE);
            return RespuestaRegistroCliente.de(cliente, cliente.getCorreo(), ROL_CLIENTE, franquicia);
        }
    }

    private static Direccion direccion(DatosRegistroCliente.DatosDireccion datos) {
        return new Direccion(datos.lineaDireccion(), datos.ciudad(), datos.region(), datos.codigoPostal(),
                datos.codigoPais());
    }

    static TarjetaCredito tarjeta(String franquicia, DatosRegistroCliente.DatosTarjeta datos) {
        String numero = datos.numero() == null ? null : datos.numero().replaceAll("[\\s-]", "");
        return switch (franquicia) {
            case "VISA" -> new TarjetaVisa(numero, datos.nombreTitular(), datos.mesVencimiento(), datos.anioVencimiento());
            case "MASTERCARD" -> new TarjetaMastercard(numero, datos.nombreTitular(), datos.mesVencimiento(),
                    datos.anioVencimiento());
            case "DINERS" -> new TarjetaDiners(numero, datos.nombreTitular(), datos.mesVencimiento(),
                    datos.anioVencimiento());
            default -> throw new IllegalArgumentException("La franquicia debe ser VISA, MASTERCARD o DINERS.");
        };
    }
}
