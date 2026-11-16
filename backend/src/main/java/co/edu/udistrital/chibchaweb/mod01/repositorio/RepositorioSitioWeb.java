package co.edu.udistrital.chibchaweb.mod01.repositorio;

import co.edu.udistrital.chibchaweb.mod01.dominio.sitios.SitioWeb;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RepositorioSitioWeb extends Repository<SitioWeb, Integer> {

    SitioWeb save(SitioWeb sitioWeb);

    default SitioWeb guardar(SitioWeb sitioWeb) {
        return save(sitioWeb);
    }

    default SitioWeb actualizar(SitioWeb sitioWeb) {
        return save(sitioWeb);
    }

    @Query("select s from SitioWeb s where s.id = :id")
    Optional<SitioWeb> buscarPorId(@Param("id") Integer id);

    @Query("select s from SitioWeb s where s.titular.id = :idCliente order by s.nombre")
    List<SitioWeb> buscarPorCliente(@Param("idCliente") Integer idCliente);
}
