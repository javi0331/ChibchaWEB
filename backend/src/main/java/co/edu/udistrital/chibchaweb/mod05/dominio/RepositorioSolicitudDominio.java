package co.edu.udistrital.chibchaweb.mod05.dominio;

import java.util.List;
import java.util.Optional;

public interface RepositorioSolicitudDominio {

    SolicitudDominio guardar(SolicitudDominio solicitud);

    SolicitudDominio actualizar(SolicitudDominio solicitud);

    Optional<SolicitudDominio> buscarPorId(Integer id);

    Optional<SolicitudDominio> buscarPorIdParaActualizar(Integer id);

    Optional<SolicitudDominio> buscarPorNumero(String numero);

    Boolean existeEnCurso(String nombreDominio);

    List<SolicitudDominio> buscarPorCriterio(CriterioBusquedaSolicitud criterio);

    String siguienteNumero();
}
