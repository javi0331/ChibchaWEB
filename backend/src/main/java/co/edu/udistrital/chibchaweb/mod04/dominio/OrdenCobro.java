package co.edu.udistrital.chibchaweb.mod04.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Contratante;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dinero;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class OrdenCobro {

    private static final String PATRON_NUMERO = "OC-[0-9]{4}-[0-9]{6}";

    private Integer id;

    private String numero;

    private Fecha fechaGeneracion;

    private Fecha fechaLimitePago;

    private EstadoOrdenCobro estado;

    private Contratante pagador;

    private List<LineaCobro> lineas = new ArrayList<>();

    private List<Pago> pagos = new ArrayList<>();

    protected OrdenCobro() {
    }

    public OrdenCobro(String numero, Contratante pagador, Fecha fechaGeneracion, Fecha fechaLimitePago, LineaCobro linea) {
        if (numero == null || !numero.matches(PATRON_NUMERO)) {
            throw new IllegalArgumentException("El número de la orden debe tener el formato OC-AAAA-NNNNNN.");
        }
        if (pagador == null) {
            throw new IllegalArgumentException("La orden requiere un pagador.");
        }
        if (fechaGeneracion == null || fechaLimitePago == null || !fechaGeneracion.esAnterior(fechaLimitePago)) {
            throw new IllegalArgumentException("La fecha límite de pago debe ser posterior a la fecha de generación.");
        }
        if (linea == null) {
            throw new IllegalArgumentException("La orden requiere al menos una línea.");
        }
        this.numero = numero;
        this.pagador = pagador;
        this.fechaGeneracion = fechaGeneracion;
        this.fechaLimitePago = fechaLimitePago;
        this.estado = EstadoOrdenCobro.PENDIENTE;
        incorporarLinea(linea);
    }

    private void incorporarLinea(LineaCobro linea) {
        linea.asignarOrden(this);
        lineas.add(linea);
    }

    public void agregarLinea(LineaCobro linea) {
        exigirPendiente();
        if (linea == null) {
            throw new IllegalArgumentException("La línea no puede ser nula.");
        }
        if (!linea.getValor().getCodigoMoneda().equals(lineas.get(0).getValor().getCodigoMoneda())) {
            throw new IllegalArgumentException("Todas las líneas de la orden deben estar en la misma moneda.");
        }
        incorporarLinea(linea);
    }

    public Dinero calcularTotal() {
        Dinero total = lineas.get(0).getValor();
        for (int i = 1; i < lineas.size(); i++) {
            total = total.sumar(lineas.get(i).getValor());
        }
        return total;
    }

    public void registrarIntento(Pago pago) {
        exigirPendiente();
        if (pago == null) {
            throw new IllegalArgumentException("El pago no puede ser nulo.");
        }
        if (pago.getEstado() != EstadoPago.EN_VERIFICACION) {
            throw new IllegalArgumentException("Un intento nuevo debe estar EN_VERIFICACION.");
        }
        Dinero total = calcularTotal();
        if (pago.getMonto().getMonto().compareTo(total.getMonto()) != 0
                || !pago.getMonto().getCodigoMoneda().equals(total.getCodigoMoneda())) {
            throw new IllegalArgumentException("El monto del pago debe ser igual al total de la orden.");
        }
        if (buscarPago(pago.getReferenciaTransaccion()) != null) {
            throw new IllegalArgumentException("Ya existe un intento con esa referencia de transacción.");
        }
        pago.asignarOrden(this);
        pagos.add(pago);
    }

    public void registrarResultado(String referencia, EstadoPago estado, String codigoAutorizacion, String codigoRespuesta) {
        Pago pago = buscarPago(referencia);
        if (pago == null) {
            throw new IllegalArgumentException("La orden no tiene un pago con esa referencia.");
        }
        pago.registrarResultado(estado, codigoAutorizacion, codigoRespuesta);
        if (pago.estaAprobado() && this.estado == EstadoOrdenCobro.PENDIENTE) {
            this.estado = EstadoOrdenCobro.PAGADA;
        }
    }

    public Boolean estaPendiente() {
        return estado == EstadoOrdenCobro.PENDIENTE;
    }

    public void anular() {
        if (pagos.stream().anyMatch(Pago::estaAprobado)) {
            throw new IllegalStateException("No se puede anular una orden con pagos aprobados.");
        }
        this.estado = EstadoOrdenCobro.ANULADA;
    }

    public Pago buscarPago(String referencia) {
        return pagos.stream().filter(p -> p.getReferenciaTransaccion().equals(referencia)).findFirst().orElse(null);
    }

    private void exigirPendiente() {
        if (estado != EstadoOrdenCobro.PENDIENTE) {
            throw new IllegalStateException("La orden ya no está pendiente.");
        }
    }

    public Integer getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public Fecha getFechaGeneracion() {
        return fechaGeneracion;
    }

    public Fecha getFechaLimitePago() {
        return fechaLimitePago;
    }

    public EstadoOrdenCobro getEstado() {
        return estado;
    }

    public Contratante getPagador() {
        return pagador;
    }

    public List<LineaCobro> getLineas() {
        return Collections.unmodifiableList(lineas);
    }

    public List<Pago> getPagos() {
        return Collections.unmodifiableList(pagos);
    }
}
