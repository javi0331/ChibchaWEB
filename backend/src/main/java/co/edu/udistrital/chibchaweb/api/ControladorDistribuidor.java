package co.edu.udistrital.chibchaweb.api;

import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.servicio.ServicioDistribuidor;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/distribuidores")
public class ControladorDistribuidor {

    private static final String ROL_DISTRIBUIDOR = "DISTRIBUIDOR";

    private final ServicioDistribuidor servicioDistribuidor;
    private final ServicioControlAcceso servicioControlAcceso;
    private final TransactionTemplate transaccion;
    private final Integer umbralPremium;

    public ControladorDistribuidor(ServicioDistribuidor servicioDistribuidor,
                                   ServicioControlAcceso servicioControlAcceso, TransactionTemplate transaccion,
                                   @Value("${chibchaweb.distribuidor.umbral-premium}") Integer umbralPremium) {
        this.umbralPremium = umbralPremium;
        this.transaccion = transaccion;
        this.servicioDistribuidor = servicioDistribuidor;
        this.servicioControlAcceso = servicioControlAcceso;
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_DISTRIBUIDORES)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public RespuestaCreacionDistribuidor crear(@Valid @RequestBody DatosDistribuidor datos) {
        DatosRegistroCliente.DatosDireccion d = datos.direccion();
        MedioPago medioPago = datos.tarjeta() == null ? null
                : ControladorCliente.tarjeta(franquicia(datos.tarjeta()), datos.tarjeta());
        Distribuidor distribuidor = servicioDistribuidor.crear(new Distribuidor(datos.nit().trim(),
                datos.razonSocial().trim(), datos.nombreContacto().trim(), datos.correo().trim(), datos.telefono(),
                new Direccion(d.lineaDireccion(), d.ciudad(), d.region(), d.codigoPostal(), d.codigoPais()),
                datos.beneficiarioCheque().trim(), medioPago));
        servicioControlAcceso.crearCuenta(distribuidor.getId(), TipoTitular.CONTRATANTE, distribuidor.getCorreo(),
                datos.contrasenia(), ROL_DISTRIBUIDOR);
        return RespuestaCreacionDistribuidor.de(distribuidor, distribuidor.getCorreo(), ROL_DISTRIBUIDOR);
    }

    private static String franquicia(DatosRegistroCliente.DatosTarjeta tarjeta) {
        return tarjeta.franquicia().trim().toUpperCase();
    }

    @RequierePermiso(CodigosPermiso.ASOCIAR_CLIENTES)
    @PostMapping("/{id}/clientes")
    public VistaDistribuidor asociarCliente(@PathVariable Integer id, @Valid @RequestBody DatosAsociacionCliente datos) {
        servicioDistribuidor.asociarCliente(id, datos.idCliente());
        return transaccion.execute(estado -> VistaDistribuidor.detalle(
                servicioDistribuidor.buscarPorId(id).orElseThrow(
                        () -> new NoSuchElementException("El distribuidor no existe."))));
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_DISTRIBUIDORES)
    @PostMapping("/{id}/reclasificacion")
    public RespuestaReclasificacion reclasificar(@PathVariable Integer id) {
        String anterior = transaccion.execute(estado -> servicioDistribuidor.buscarPorId(id)
                .orElseThrow(() -> new NoSuchElementException("El distribuidor no existe."))
                .getCategoria().name());
        Boolean cambio = servicioDistribuidor.reclasificar(id, FechaHora.ahora().getFecha());
        return transaccion.execute(estado -> {
            Distribuidor distribuidor = servicioDistribuidor.buscarPorId(id).orElseThrow(
                    () -> new NoSuchElementException("El distribuidor no existe."));
            return new RespuestaReclasificacion(cambio, distribuidor.getTotalDominiosActivos(), umbralPremium,
                    anterior, distribuidor.getCategoria().name(),
                    distribuidor.getFechaVigenciaCategoria().toString(), VistaDistribuidor.detalle(distribuidor));
        });
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_DISTRIBUIDORES)
    @GetMapping
    public List<VistaDistribuidor> listar(
            @RequestParam(required = false) @Size(max = 120, message = "La razón social admite hasta 120 caracteres.") String razonSocial,
            @RequestParam(required = false) @Size(max = 20, message = "El NIT admite hasta 20 caracteres.") String nit,
            @RequestParam(required = false) @Size(max = 2, message = "El país debe ser un código ISO de 2 letras.") String codigoPais,
            @RequestParam(required = false) CategoriaDistribuidor categoria,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "La página debe ser mayor o igual a 1.") Integer pagina,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "El tamaño de página debe ser mayor o igual a 1.")
            @Max(value = 50, message = "El tamaño de página admite hasta 50.") Integer tamanio) {
        CriterioBusquedaDistribuidor criterio = new CriterioBusquedaDistribuidor(pagina);
        criterio.setTamanioPagina(tamanio);
        criterio.setRazonSocial(texto(razonSocial));
        criterio.setNit(texto(nit));
        criterio.setCodigoPais(texto(codigoPais) == null ? null : texto(codigoPais).toUpperCase());
        criterio.setCategoria(categoria);
        return servicioDistribuidor.buscar(criterio).stream().map(VistaDistribuidor::resumen).toList();
    }

    @RequierePermiso(CodigosPermiso.GESTIONAR_DISTRIBUIDORES)
    @GetMapping("/{id}")
    public VistaDistribuidor consultar(@PathVariable Integer id) {
        return transaccion.execute(estado -> VistaDistribuidor.detalle(
                servicioDistribuidor.buscarPorId(id).orElseThrow(
                        () -> new NoSuchElementException("El distribuidor no existe."))));
    }

    private static String texto(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
