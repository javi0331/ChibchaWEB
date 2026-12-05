package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.Plataforma;
import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import java.util.List;

public interface ServicioSitioWeb {

    SitioWeb registrar(Integer idCliente, SitioWeb sitioWeb);

    SitioWeb registrar(Integer idCliente, String nombre, Plataforma plataforma, Integer idPaquete, Integer idPlan);

    SitioWeb actualizar(SitioWeb sitioWeb);

    SitioWeb actualizar(Integer idCliente, Integer idSitioWeb, Integer idPaquete, Integer idPlan,
                        Plataforma plataforma);

    void darDeBaja(Integer idSitioWeb);

    SitioWeb darDeBaja(Integer idCliente, Integer idSitioWeb);

    List<SitioWeb> buscarPorCliente(Integer idCliente);

    List<SitioWeb> listarPorCobrar(Fecha fecha);

    void registrarCobroGenerado(Integer idSitioWeb);
}
