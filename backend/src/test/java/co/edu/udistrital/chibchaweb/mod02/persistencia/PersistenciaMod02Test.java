package co.edu.udistrital.chibchaweb.mod02.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.Fecha;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import co.edu.udistrital.chibchaweb.mod02.dominio.AgenteSoporte;
import co.edu.udistrital.chibchaweb.mod02.dominio.CategoriaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.CriterioBusquedaEmpleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.Distribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.Empleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.EstadoEmpleado;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioDistribuidor;
import co.edu.udistrital.chibchaweb.mod02.dominio.RepositorioEmpleado;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebasmod02;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@Transactional
class PersistenciaMod02Test {

    @Autowired
    private RepositorioEmpleado repositorioEmpleado;

    @Autowired
    private RepositorioDistribuidor repositorioDistribuidor;

    @Autowired
    private RepositorioCliente repositorioCliente;

    @PersistenceContext
    private EntityManager entityManager;

    private AgenteSoporte agente(String documento, String correo) {
        return new AgenteSoporte(TipoDocumento.CC, documento, "Sara", "Rojas", correo, "+573001112233",
                "Soporte técnico", new Fecha(2026, 3, 1), "DNS");
    }

    private Distribuidor distribuidor(String nit, String razon) {
        return new Distribuidor(nit, razon, "Camila Ortiz", razon.toLowerCase().replace(" ", "") + "@mail.co",
                "+576011234567", new Direccion("Calle 100 # 15-20", "Bogota", "Cundinamarca", "110111", "CO"),
                razon, new TarjetaVisa("4111111111111111", "DISTRIBUIDOR", 12,
                LocalDate.now(ZoneOffset.UTC).getYear() + 2));
    }

    @Test
    void elEmpleadoYElAgenteSeGuardanYSeRecuperanPorSuTipo() {
        Empleado empleado = repositorioEmpleado.guardar(new Empleado(TipoDocumento.CC, "7000000001", "Luis", "Mora",
                "luis.mora@chibchaweb.com", "+573001112244", "Analista de cobros", "Finanzas", new Fecha(2026, 1, 5)));
        AgenteSoporte agente = (AgenteSoporte) repositorioEmpleado.guardar(agente("7000000002", "sara@chibchaweb.com"));
        entityManager.flush();
        entityManager.clear();

        Empleado leidoEmpleado = repositorioEmpleado.buscarPorId(empleado.getId()).orElseThrow();
        Empleado leidoAgente = repositorioEmpleado.buscarPorDocumento(TipoDocumento.CC, "7000000002").orElseThrow();
        assertFalse(leidoEmpleado instanceof AgenteSoporte);
        assertEquals(new Fecha(2026, 1, 5), leidoEmpleado.getFechaIngreso());
        assertEquals("Finanzas", leidoEmpleado.getArea());
        AgenteSoporte tipado = assertInstanceOf(AgenteSoporte.class, leidoAgente);
        assertEquals(agente.getId(), tipado.getId());
        assertTrue(tipado.estaHabilitado());
        assertEquals("Agente de soporte técnico", tipado.getCargo());
    }

    @Test
    void laBusquedaPorCriterioFiltraYPagina() {
        repositorioEmpleado.guardar(new Empleado(TipoDocumento.CC, "7000000011", "Ana María", "Pérez",
                "ana.perez@chibchaweb.com", "+573001112255", "Analista de cobros", "Finanzas", new Fecha(2026, 1, 5)));
        Empleado inactivo = repositorioEmpleado.guardar(new Empleado(TipoDocumento.CC, "7000000012", "Ana", "Torres",
                "ana.torres@chibchaweb.com", "+573001112266", "Analista de cobros", "Finanzas", new Fecha(2026, 1, 6)));
        inactivo.inactivar();
        repositorioEmpleado.actualizar(inactivo);
        entityManager.flush();
        entityManager.clear();

        CriterioBusquedaEmpleado porNombre = new CriterioBusquedaEmpleado(1);
        porNombre.setNombre("ana");
        assertEquals(2, repositorioEmpleado.buscarPorCriterio(porNombre).size());

        CriterioBusquedaEmpleado activos = new CriterioBusquedaEmpleado(1);
        activos.setNombre("ana");
        activos.setEstado(EstadoEmpleado.ACTIVO);
        assertEquals(1, repositorioEmpleado.buscarPorCriterio(activos).size());

        CriterioBusquedaEmpleado comodin = new CriterioBusquedaEmpleado(1);
        comodin.setNombre("%");
        assertTrue(repositorioEmpleado.buscarPorCriterio(comodin).isEmpty());

        CriterioBusquedaEmpleado segundaPagina = new CriterioBusquedaEmpleado(2);
        segundaPagina.setNombre("ana");
        segundaPagina.setTamanioPagina(1);
        assertEquals(1, repositorioEmpleado.buscarPorCriterio(segundaPagina).size());
    }

    @Test
    void elDistribuidorGuardaSuCarteraYSeBuscaPorNitClienteYCriterio() {
        Cliente cliente = repositorioCliente.guardar(new Cliente(TipoDocumento.CC, "7100000001", "Pedro", "Gil",
                "pedro.gil@correo.co", "+573001119900",
                new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", "110111", "CO"),
                new TarjetaVisa("4111111111111111", "PEDRO GIL", 12, LocalDate.now(ZoneOffset.UTC).getYear() + 2),
                new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora())));
        Distribuidor nuevo = distribuidor("900123456", "Andina Web");
        nuevo.agregarClienteCartera(cliente);
        Distribuidor guardado = repositorioDistribuidor.guardar(nuevo);
        entityManager.flush();
        entityManager.clear();

        Distribuidor leido = repositorioDistribuidor.buscarPorNit("900123456").orElseThrow();
        assertEquals(guardado.getId(), leido.getId());
        assertEquals(TipoDocumento.NIT, leido.getTipoDocumento());
        assertEquals(CategoriaDistribuidor.BASICO, leido.getCategoria());
        assertEquals(1, leido.getCartera().size());
        assertEquals(1, leido.getMediosPago().size());
        assertEquals(guardado.getId(), repositorioDistribuidor.buscarPorCliente(cliente.getId()).orElseThrow().getId());
        assertTrue(repositorioDistribuidor.listarActivos().stream().anyMatch(d -> d.getId().equals(guardado.getId())));

        CriterioBusquedaDistribuidor criterio = new CriterioBusquedaDistribuidor(1);
        criterio.setRazonSocial("andina");
        criterio.setCodigoPais("CO");
        criterio.setCategoria(CategoriaDistribuidor.BASICO);
        List<Distribuidor> encontrados = repositorioDistribuidor.buscarPorCriterio(criterio);
        assertTrue(encontrados.stream().anyMatch(d -> d.getId().equals(guardado.getId())));
        criterio.setCodigoPais("EC");
        assertTrue(repositorioDistribuidor.buscarPorCriterio(criterio).isEmpty());
    }
}
