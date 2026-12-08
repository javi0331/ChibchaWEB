package co.edu.udistrital.chibchaweb.mod09.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.Contratante;
import co.edu.udistrital.chibchaweb.mod01.dominio.Periodo;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioSitioWeb;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioDistribuidor;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoOrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.EstadoPago;
import co.edu.udistrital.chibchaweb.mod04.dominio.LineaCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.OrdenCobro;
import co.edu.udistrital.chibchaweb.mod04.dominio.Pago;
import co.edu.udistrital.chibchaweb.mod04.dominio.RepositorioOrdenCobro;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class RepositorioOrdenCobroProxy extends RepositorioConContingencia implements RepositorioOrdenCobro {

    private static final String ENTIDAD = "OrdenCobro";

    private final RepositorioOrdenCobro repositorioReal;
    private final RepositorioCliente repositorioCliente;
    private final RepositorioDistribuidor repositorioDistribuidor;
    private final RepositorioSitioWeb repositorioSitioWeb;

    public RepositorioOrdenCobroProxy(@Qualifier("mapeadorOrdenCobro") RepositorioOrdenCobro repositorioReal,
                                      GestorArchivoContingencia gestor,
                                      @Value("${chibchaweb.contingencia.timeout-segundos:5}") Integer tiempoMaximoEsperaSegundos,
                                      EntityManager entityManager,
                                      @Qualifier("mapeadorCliente") RepositorioCliente repositorioCliente,
                                      RepositorioDistribuidor repositorioDistribuidor,
                                      @Qualifier("mapeadorSitioWeb") RepositorioSitioWeb repositorioSitioWeb) {
        super(gestor, tiempoMaximoEsperaSegundos, entityManager);
        this.repositorioReal = repositorioReal;
        this.repositorioCliente = repositorioCliente;
        this.repositorioDistribuidor = repositorioDistribuidor;
        this.repositorioSitioWeb = repositorioSitioWeb;
    }

    @Override
    public String obtenerEntidad() {
        return ENTIDAD;
    }

    @Override
    public OrdenCobro guardar(OrdenCobro orden) {
        return escribir(() -> repositorioReal.guardar(orden), TipoOperacion.CREAR, () -> instantanea(orden));
    }

    @Override
    public OrdenCobro actualizar(OrdenCobro orden) {
        return escribir(() -> repositorioReal.actualizar(orden), TipoOperacion.ACTUALIZAR, () -> instantanea(orden));
    }

    @Override
    public Optional<OrdenCobro> buscarPorId(Integer id) {
        return leer(() -> repositorioReal.buscarPorId(id));
    }

    @Override
    public Optional<OrdenCobro> buscarPorIdParaActualizar(Integer id) {
        return leer(() -> repositorioReal.buscarPorIdParaActualizar(id));
    }

    @Override
    public List<OrdenCobro> buscarPendientes() {
        return leer(repositorioReal::buscarPendientes);
    }

    @Override
    public List<OrdenCobro> buscarTodas() {
        return leer(repositorioReal::buscarTodas);
    }

    @Override
    public Optional<OrdenCobro> buscarPorReferenciaPago(String referencia) {
        return leer(() -> repositorioReal.buscarPorReferenciaPago(referencia));
    }

    @Override
    public List<OrdenCobro> buscarPendientesPorPagador(Integer idContratante) {
        return leer(() -> repositorioReal.buscarPendientesPorPagador(idContratante));
    }

    @Override
    public List<OrdenCobro> buscarPorPagador(Integer idContratante, Periodo periodo) {
        return leer(() -> repositorioReal.buscarPorPagador(idContratante, periodo));
    }

    @Override
    public String siguienteNumero() {
        return leer(repositorioReal::siguienteNumero);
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
        Integer idPagador = entero(contenido, "idPagador");
        Optional<Contratante> pagador = pagador(idPagador);
        if (pagador.isEmpty()) {
            return false;
        }
        JsonNode lineas = contenido.path("lineas");
        if (lineas.isEmpty()) {
            return false;
        }
        Periodo dia = new Periodo(fecha(contenido, "fechaGeneracion"), fecha(contenido, "fechaGeneracion"));
        Set<String> firma = firma(lineas);
        boolean yaAplicado = repositorioReal.buscarPorPagador(idPagador, dia).stream()
                .anyMatch(existente -> firma(existente).equals(firma));
        if (yaAplicado) {
            return true;
        }
        OrdenCobro orden = null;
        for (JsonNode nodo : lineas) {
            Optional<SitioWeb> sitio = repositorioSitioWeb.buscarPorId(entero(nodo, "idSitio"));
            if (sitio.isEmpty()) {
                return false;
            }
            LineaCobro linea = new LineaCobro(sitio.get(),
                    new Periodo(fecha(nodo, "periodoInicio"), fecha(nodo, "periodoFin")),
                    dinero(requerido(nodo, "valor")), texto(nodo, "concepto"));
            if (orden == null) {
                orden = new OrdenCobro(repositorioReal.siguienteNumero(), pagador.get(), fecha(contenido, "fechaGeneracion"),
                        fecha(contenido, "fechaLimitePago"), linea);
            } else {
                orden.agregarLinea(linea);
            }
        }
        repositorioReal.guardar(orden);
        return true;
    }

    private Boolean reintegrarActualizacion(JsonNode contenido) {
        Optional<OrdenCobro> encontrada = repositorioReal.buscarPorIdParaActualizar(entero(contenido, "id"));
        if (encontrada.isEmpty()) {
            return false;
        }
        OrdenCobro orden = encontrada.get();
        for (JsonNode nodo : contenido.path("pagos")) {
            String referencia = texto(nodo, "referencia");
            if (orden.buscarPago(referencia) == null) {
                orden.registrarIntento(new Pago(dinero(requerido(nodo, "monto")), texto(nodo, "descripcionMedioPago"),
                        referencia, fechaHora(nodo, "fechaHora")));
            }
            Pago pago = orden.buscarPago(referencia);
            EstadoPago estado = EstadoPago.valueOf(texto(nodo, "estado"));
            if (estado != EstadoPago.EN_VERIFICACION && pago.getEstado() == EstadoPago.EN_VERIFICACION) {
                orden.registrarResultado(referencia, estado, texto(nodo, "codigoAutorizacion"),
                        texto(nodo, "codigoRespuesta"));
            }
            String comprobante = texto(nodo, "numeroComprobante");
            if (comprobante != null && pago.getNumeroComprobante() == null && pago.estaAprobado()) {
                pago.asignarComprobante(comprobante);
            }
        }
        if (EstadoOrdenCobro.ANULADA.name().equals(texto(contenido, "estado")) && orden.estaPendiente()) {
            orden.anular();
        }
        repositorioReal.actualizar(orden);
        return true;
    }

    private Optional<Contratante> pagador(Integer id) {
        Optional<Contratante> cliente = repositorioCliente.buscarPorId(id).map(c -> (Contratante) c);
        if (cliente.isPresent()) {
            return cliente;
        }
        return repositorioDistribuidor.buscarPorId(id).map(d -> (Contratante) d);
    }

    private static Set<String> firma(JsonNode lineas) {
        Set<String> firma = new TreeSet<>();
        for (JsonNode nodo : lineas) {
            firma.add(entero(nodo, "idSitio") + "|" + texto(nodo, "periodoInicio"));
        }
        return firma;
    }

    private static Set<String> firma(OrdenCobro orden) {
        Set<String> firma = new TreeSet<>();
        for (LineaCobro linea : orden.getLineas()) {
            firma.add(linea.getSitioWeb().getId() + "|" + linea.getPeriodo().getInicio());
        }
        return firma;
    }

    private static String instantanea(OrdenCobro orden) {
        ObjectNode nodo = objeto();
        nodo.put("id", orden.getId());
        nodo.put("numero", orden.getNumero());
        nodo.put("estado", orden.getEstado().name());
        nodo.put("idPagador", orden.getPagador().getId());
        poner(nodo, "fechaGeneracion", orden.getFechaGeneracion());
        poner(nodo, "fechaLimitePago", orden.getFechaLimitePago());
        ArrayNode lineas = nodo.putArray("lineas");
        for (LineaCobro linea : orden.getLineas()) {
            ObjectNode datos = lineas.addObject();
            datos.put("idSitio", linea.getSitioWeb().getId());
            datos.put("concepto", linea.getConcepto());
            poner(datos, "periodoInicio", linea.getPeriodo().getInicio());
            poner(datos, "periodoFin", linea.getPeriodo().getFin());
            datos.set("valor", nodoDinero(linea.getValor()));
        }
        ArrayNode pagos = nodo.putArray("pagos");
        List<Pago> intentos = new ArrayList<>(orden.getPagos());
        for (Pago pago : intentos) {
            ObjectNode datos = pagos.addObject();
            datos.put("referencia", pago.getReferenciaTransaccion());
            poner(datos, "fechaHora", pago.getFechaHora());
            datos.set("monto", nodoDinero(pago.getMonto()));
            datos.put("descripcionMedioPago", pago.getDescripcionMedioPago());
            datos.put("estado", pago.getEstado().name());
            datos.put("codigoAutorizacion", pago.getCodigoAutorizacion());
            datos.put("codigoRespuesta", pago.getCodigoRespuesta());
            datos.put("numeroComprobante", pago.getNumeroComprobante());
        }
        return nodo.toString();
    }
}
