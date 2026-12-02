package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import java.util.List;

public interface ServicioSitioWeb {

    SitioWeb registrar(Integer idCliente, SitioWeb sitioWeb);

    SitioWeb actualizar(SitioWeb sitioWeb);

    void darDeBaja(Integer idSitioWeb);

    List<SitioWeb> buscarPorCliente(Integer idCliente);
}
