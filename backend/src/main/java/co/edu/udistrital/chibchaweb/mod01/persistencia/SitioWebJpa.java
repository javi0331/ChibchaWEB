package co.edu.udistrital.chibchaweb.mod01.persistencia;

import co.edu.udistrital.chibchaweb.mod01.dominio.SitioWeb;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface SitioWebJpa extends Repository<SitioWeb, Integer> {

    SitioWeb save(SitioWeb sitioWeb);

    @Query("select s from SitioWeb s where s.id = :id")
    Optional<SitioWeb> buscarPorId(@Param("id") Integer id);

    @Query("select s from SitioWeb s where s.titular.id = :idCliente order by s.nombre")
    List<SitioWeb> buscarPorCliente(@Param("idCliente") Integer idCliente);
}
