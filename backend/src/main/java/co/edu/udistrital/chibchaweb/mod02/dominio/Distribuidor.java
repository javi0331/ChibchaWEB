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

    public static final int RAZON_SOCIAL_MAXIMO = 120;
    public static final int NOMBRE_CONTACTO_MAXIMO = 80;
    public static final int BENEFICIARIO_MAXIMO = 120;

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
        this.razonSocial = exigirTexto(razonSocial, RAZON_SOCIAL_MAXIMO, "La razón social es obligatoria y admite hasta 120 caracteres.");
        this.nombreContacto = exigirTexto(nombreContacto, NOMBRE_CONTACTO_MAXIMO, "El nombre de contacto es obligatorio y admite hasta 80 caracteres.");
        this.beneficiarioCheque = exigirTexto(beneficiarioCheque, BENEFICIARIO_MAXIMO, "El beneficiario del cheque es obligatorio y admite hasta 120 caracteres.");
        this.categoria = CategoriaDistribuidor.BASICO;
        this.fechaVigenciaCategoria = FechaHora.ahora().getFecha();
    }

    @Override
    public String obtenerNombreCompleto() {
        return razonSocial;
    }

    public void actualizarDatos(String razonSocial, String nombreContacto) {
        String razon = exigirTexto(razonSocial, RAZON_SOCIAL_MAXIMO, "La razón social es obligatoria y admite hasta 120 caracteres.");
        String contacto = exigirTexto(nombreContacto, NOMBRE_CONTACTO_MAXIMO, "El nombre de contacto es obligatorio y admite hasta 80 caracteres.");
        this.razonSocial = razon;
        this.nombreContacto = contacto;
    }

    public void cambiarBeneficiarioCheque(String beneficiarioCheque) {
        this.beneficiarioCheque = exigirTexto(beneficiarioCheque, BENEFICIARIO_MAXIMO, "El beneficiario del cheque es obligatorio y admite hasta 120 caracteres.");
    }

    private static String exigirTexto(String valor, int maximo, String mensaje) {
        if (valor == null || valor.isBlank() || valor.length() > maximo) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor;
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
