package co.edu.udistrital.chibchaweb.mod02.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Contratante;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Dominio;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.MedioPago;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

public class Distribuidor extends Contratante {

    private String razonSocial;

    private String nombreContacto;

    private String beneficiarioCheque;

    private CategoriaDistribuidor categoria;

    private Fecha fechaVigenciaCategoria;

    private List<Cliente> cartera = new ArrayList<>();

    protected Distribuidor() {
    }

    public Distribuidor(String nit, String razonSocial, String nombreContacto, String correo, String telefono,
                        Direccion direccion, String beneficiarioCheque, MedioPago medioPago) {
        super(TipoDocumento.NIT, nit, correo, telefono, direccion, medioPago);
        this.razonSocial = razonSocial;
        this.nombreContacto = nombreContacto;
        this.beneficiarioCheque = beneficiarioCheque;
        this.categoria = CategoriaDistribuidor.BASICO;
        this.fechaVigenciaCategoria = FechaHora.ahora().getFecha();
    }

    @Override
    public String obtenerNombreCompleto() {
        return razonSocial;
    }

    public void actualizarDatos(String razonSocial, String nombreContacto) {
        this.razonSocial = razonSocial;
        this.nombreContacto = nombreContacto;
    }

    public void cambiarBeneficiarioCheque(String beneficiarioCheque) {
        this.beneficiarioCheque = beneficiarioCheque;
    }

    public void agregarClienteCartera(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("El cliente es obligatorio.");
        }
        boolean yaEnCartera = cartera.stream().anyMatch(c -> c.getId() != null && c.getId().equals(cliente.getId()));
        if (!yaEnCartera) {
            cartera.add(cliente);
        }
    }

    public void retirarClienteCartera(Integer idCliente) {
        Cliente cliente = cartera.stream()
                .filter(c -> c.getId() != null && c.getId().equals(idCliente))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("El cliente no está en la cartera."));
        cartera.remove(cliente);
    }

    public Boolean recalcularCategoria(Integer umbralPremium, Fecha fecha) {
        CategoriaDistribuidor nueva = getTotalDominiosActivos() > umbralPremium
                ? CategoriaDistribuidor.PREMIUM
                : CategoriaDistribuidor.BASICO;
        if (nueva == categoria) {
            return false;
        }
        this.categoria = nueva;
        this.fechaVigenciaCategoria = fecha;
        return true;
    }

    public Boolean esPremium() {
        return categoria == CategoriaDistribuidor.PREMIUM;
    }

    public Integer getTotalDominiosActivos() {
        return (int) cartera.stream()
                .flatMap(cliente -> cliente.getSitiosWeb().stream())
                .flatMap(sitio -> sitio.getDominios().stream())
                .filter(Dominio::estaActivo)
                .count();
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public String getNombreContacto() {
        return nombreContacto;
    }

    public String getBeneficiarioCheque() {
        return beneficiarioCheque;
    }

    public CategoriaDistribuidor getCategoria() {
        return categoria;
    }

    public Fecha getFechaVigenciaCategoria() {
        return fechaVigenciaCategoria;
    }

    public List<Cliente> getCartera() {
        return Collections.unmodifiableList(cartera);
    }
}
