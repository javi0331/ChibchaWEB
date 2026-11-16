package co.edu.udistrital.chibchaweb.mod01.servicio;

import co.edu.udistrital.chibchaweb.mod01.dominio.sitios.SitioWeb;
import java.util.List;

public interface ServicioSitioWeb {

    List<SitioWeb> buscarPorCliente(Integer idCliente);
}
