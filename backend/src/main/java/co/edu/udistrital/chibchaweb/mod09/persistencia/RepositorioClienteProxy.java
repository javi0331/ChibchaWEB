package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.CriterioBusquedaCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.EstadoContratante;
import co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaDiners;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaMastercard;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod09.dominio.ContextoCuentaPendiente;
import co.edu.udistrital.chibchaweb.mod09.dominio.CredencialCuenta;
import co.edu.udistrital.chibchaweb.mod09.dominio.RepositorioCuentaUsuario;
import co.edu.udistrital.chibchaweb.mod09.dominio.TipoTitular;
import co.edu.udistrital.chibchaweb.mod09.servicio.ServicioControlAcceso;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class RepositorioClienteProxy extends RepositorioConContingencia implements RepositorioCliente {

    private static final String ENTIDAD = "Cliente";

    private static final String ROL_CLIENTE = "CLIENTE";

    private final RepositorioCliente repositorioReal;
    private final ServicioControlAcceso servicioControlAcceso;
    private final RepositorioCuentaUsuario repositorioCuenta;

    public RepositorioClienteProxy(@Qualifier("mapeadorCliente") RepositorioCliente repositorioReal,
                                   GestorArchivoContingencia gestor,
                                   @Value("${chibchaweb.contingencia.timeout-segundos:5}") Integer tiempoMaximoEsperaSegundos,
                                   EntityManager entityManager, ServicioControlAcceso servicioControlAcceso,
                                   RepositorioCuentaUsuario repositorioCuenta) {
        super(gestor, tiempoMaximoEsperaSegundos, entityManager);
        this.repositorioReal = repositorioReal;
        this.servicioControlAcceso = servicioControlAcceso;
        this.repositorioCuenta = repositorioCuenta;
    }

    @Override
    public String obtenerEntidad() {
        return ENTIDAD;
    }

    @Override
    public Cliente guardar(Cliente cliente) {
        return escribir(() -> repositorioReal.guardar(cliente), TipoOperacion.CREAR, () -> instantaneaConCuenta(cliente));
    }

    @Override
    public Cliente actualizar(Cliente cliente) {
        return escribir(() -> repositorioReal.actualizar(cliente), TipoOperacion.ACTUALIZAR, () -> instantanea(cliente));
    }

    @Override
    public Optional<Cliente> buscarPorId(Integer id) {
        return leer(() -> repositorioReal.buscarPorId(id));
    }

    @Override
    public Optional<Cliente> buscarPorIdParaActualizar(Integer id) {
        return leer(() -> repositorioReal.buscarPorIdParaActualizar(id));
    }

    @Override
    public Optional<Cliente> buscarPorDocumento(TipoDocumento tipoDocumento, String numeroDocumento) {
        return leerOmitiendoCaida(() -> repositorioReal.buscarPorDocumento(tipoDocumento, numeroDocumento),
                Optional.empty());
    }

    @Override
    public List<Cliente> buscarPorCriterio(CriterioBusquedaCliente criterio) {
        return leer(() -> repositorioReal.buscarPorCriterio(criterio));
    }

    @Override
    public Boolean reintegrar(RegistroContingencia registro) {
        JsonNode contenido = leerJson(registro.getContenido());
        if (registro.getTipoOperacion() == TipoOperacion.CREAR) {
            return reintegrarCreacion(contenido);
        }
        return reintegrarActualizacion(contenido);
    }

    private Boolean reintegrarCreacion(JsonNode contenido) {
        TipoDocumento tipoDocumento = TipoDocumento.valueOf(texto(contenido, "tipoDocumento"));
        Optional<Cliente> existente = repositorioReal.buscarPorDocumento(tipoDocumento, texto(contenido, "numeroDocumento"));
        if (existente.isPresent()) {
            Cliente cliente = existente.get();
            return cliente.getCorreo().equalsIgnoreCase(texto(contenido, "correo"))
                    && repositorioCuenta.buscarPorTitular(cliente.getId(), TipoTitular.CONTRATANTE).isPresent();
        }
        JsonNode cuenta = contenido.get("cuenta");
        if (cuenta == null || !cuenta.isObject()) {
            return false;
        }
        Cliente cliente = reconstruir(contenido, tipoDocumento);
        Cliente guardado = repositorioReal.guardar(cliente);
        crearCuentaPendiente(guardado, cuenta);
        return true;
    }

    private void crearCuentaPendiente(Cliente cliente, JsonNode cuenta) {
        CredencialCuenta credencial = new CredencialCuenta(texto(cuenta, "hashContrasenia"), texto(cuenta, "salContrasenia"));
        servicioControlAcceso.crearCuenta(cliente.getId(), TipoTitular.CONTRATANTE, cliente.getCorreo(), credencial,
                ROL_CLIENTE);
    }

    private Boolean reintegrarActualizacion(JsonNode contenido) {
        Optional<Cliente> encontrado = repositorioReal.buscarPorIdParaActualizar(entero(contenido, "id"));
        if (encontrado.isEmpty()) {
            return false;
        }
        Cliente cliente = encontrado.get();
        cliente.actualizarNombres(texto(contenido, "nombres"), texto(contenido, "apellidos"));
        cliente.actualizarContacto(texto(contenido, "correo"), texto(contenido, "telefono"));
        cliente.cambiarDireccion(direccion(requerido(contenido, "direccion")));
        for (AutorizacionTratamientoDatos autorizacion : autorizaciones(contenido)) {
            cliente.registrarAutorizacion(autorizacion);
        }
        aplicarMediosPago(cliente, contenido);
        if (EstadoContratante.INACTIVO.name().equals(texto(contenido, "estado")) && cliente.estaActivo()) {
            cliente.darDeBaja();
        }
        repositorioReal.actualizar(cliente);
        return true;
    }

    private static void aplicarMediosPago(Cliente cliente, JsonNode contenido) {
        Set<Integer> idsConservados = new HashSet<>();
        Set<String> numerosActuales = new HashSet<>();
        for (MedioPago medio : cliente.getMediosPago()) {
            if (medio instanceof TarjetaCredito tarjeta) {
                numerosActuales.add(tarjeta.obtenerNumeroCompleto());
            }
        }
        List<TarjetaCredito> nuevas = new ArrayList<>();
        for (JsonNode nodo : contenido.path("tarjetas")) {
            Integer id = entero(nodo, "id");
            if (id != null) {
                idsConservados.add(id);
            } else if (!numerosActuales.contains(texto(nodo, "numero"))) {
                nuevas.add(tarjeta(nodo));
            }
        }
        nuevas.forEach(cliente::agregarMedioPago);
        if (!EstadoContratante.ACTIVO.name().equals(texto(contenido, "estado"))) {
            return;
        }
        List<Integer> retirables = new ArrayList<>();
        for (MedioPago medio : cliente.getMediosPago()) {
            if (medio.getId() != null && !idsConservados.contains(medio.getId())) {
                retirables.add(medio.getId());
            }
        }
        retirables.forEach(cliente::retirarMedioPago);
    }

    private static Cliente reconstruir(JsonNode contenido, TipoDocumento tipoDocumento) {
        JsonNode tarjetas = contenido.path("tarjetas");
        List<AutorizacionTratamientoDatos> autorizaciones = autorizaciones(contenido);
        if (tarjetas.isEmpty() || autorizaciones.isEmpty()) {
            throw new IllegalArgumentException("El registro del cliente no trae medio de pago o autorizacion.");
        }
        Cliente cliente = new Cliente(tipoDocumento, texto(contenido, "numeroDocumento"), texto(contenido, "nombres"),
                texto(contenido, "apellidos"), texto(contenido, "correo"), texto(contenido, "telefono"),
                direccion(requerido(contenido, "direccion")), tarjeta(tarjetas.get(0)), autorizaciones.get(0));
        for (int i = 1; i < tarjetas.size(); i++) {
            cliente.agregarMedioPago(tarjeta(tarjetas.get(i)));
        }
        autorizaciones.stream().skip(1).forEach(cliente::registrarAutorizacion);
        return cliente;
    }

    private static List<AutorizacionTratamientoDatos> autorizaciones(JsonNode contenido) {
        List<AutorizacionTratamientoDatos> resultado = new ArrayList<>();
        for (JsonNode nodo : contenido.path("autorizaciones")) {
            resultado.add(new AutorizacionTratamientoDatos(texto(nodo, "versionPolitica"), fechaHora(nodo, "fechaAceptacion")));
        }
        return resultado;
    }

    private static TarjetaCredito tarjeta(JsonNode nodo) {
        String numero = texto(nodo, "numero");
        String titular = texto(nodo, "nombreTitular");
        Integer mes = entero(nodo, "mesVencimiento");
        Integer anio = entero(nodo, "anioVencimiento");
        return switch (texto(nodo, "franquicia")) {
            case "VISA" -> new TarjetaVisa(numero, titular, mes, anio);
            case "MASTERCARD" -> new TarjetaMastercard(numero, titular, mes, anio);
            case "DINERS" -> new TarjetaDiners(numero, titular, mes, anio);
            default -> throw new IllegalArgumentException("Franquicia de tarjeta desconocida.");
        };
    }

    private static String instantaneaConCuenta(Cliente cliente) {
        ObjectNode nodo = (ObjectNode) leerJson(instantanea(cliente));
        ContextoCuentaPendiente.actual().ifPresent(contexto -> {
            ObjectNode cuenta = nodo.putObject("cuenta");
            cuenta.put("hashContrasenia", contexto.getCredencial().hash());
            cuenta.put("salContrasenia", contexto.getCredencial().sal());
        });
        return nodo.toString();
    }

    private static String instantanea(Cliente cliente) {
        ObjectNode nodo = objeto();
        nodo.put("id", cliente.getId());
        nodo.put("tipoDocumento", cliente.getTipoDocumento().name());
        nodo.put("numeroDocumento", cliente.getNumeroDocumento());
        nodo.put("nombres", cliente.getNombres());
        nodo.put("apellidos", cliente.getApellidos());
        nodo.put("correo", cliente.getCorreo());
        nodo.put("telefono", cliente.getTelefono());
        nodo.put("estado", cliente.getEstado().name());
        nodo.set("direccion", nodoDireccion(cliente.getDireccion()));
        ArrayNode tarjetas = nodo.putArray("tarjetas");
        for (MedioPago medio : cliente.getMediosPago()) {
            if (medio instanceof TarjetaCredito tarjeta) {
                ObjectNode datos = tarjetas.addObject();
                datos.put("id", tarjeta.getId());
                datos.put("franquicia", franquicia(tarjeta));
                datos.put("numero", tarjeta.obtenerNumeroCompleto());
                datos.put("nombreTitular", tarjeta.getNombreTitular());
                datos.put("mesVencimiento", tarjeta.getMesVencimiento());
                datos.put("anioVencimiento", tarjeta.getAnioVencimiento());
            }
        }
        ArrayNode autorizaciones = nodo.putArray("autorizaciones");
        for (AutorizacionTratamientoDatos autorizacion : cliente.getAutorizaciones()) {
            ObjectNode datos = autorizaciones.addObject();
            datos.put("versionPolitica", autorizacion.getVersionPolitica());
            poner(datos, "fechaAceptacion", autorizacion.getFechaAceptacion());
        }
        return nodo.toString();
    }

    private static String franquicia(TarjetaCredito tarjeta) {
        if (tarjeta instanceof TarjetaVisa) {
            return "VISA";
        }
        if (tarjeta instanceof TarjetaMastercard) {
            return "MASTERCARD";
        }
        if (tarjeta instanceof TarjetaDiners) {
            return "DINERS";
        }
        throw new IllegalArgumentException("Franquicia de tarjeta desconocida.");
    }
}
