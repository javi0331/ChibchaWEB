package co.edu.udistrital.chibchaweb.mod02.persistencia;

import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface DistribuidorJpa extends Repository<Distribuidor, Integer>, JpaSpecificationExecutor<Distribuidor> {

    Distribuidor save(Distribuidor distribuidor);

    @Query("select d from Distribuidor d where d.id = :id")
    Optional<Distribuidor> buscarPorId(@Param("id") Integer id);

    @Query("select d from Distribuidor d where d.tipoDocumento = co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento.NIT and d.numeroDocumento = :nit")
    Optional<Distribuidor> buscarPorNit(@Param("nit") String nit);

    @Query("select d from Distribuidor d join d.cartera c where c.id = :idCliente")
    Optional<Distribuidor> buscarPorCliente(@Param("idCliente") Integer idCliente);

    @Query("select d from Distribuidor d where d.estado = co.edu.udistrital.chibchaweb.mod01.dominio.EstadoContratante.ACTIVO order by d.razonSocial")
    List<Distribuidor> listarActivos();
}
