package co.edu.udistrital.chibchaweb.mod01.persistencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.edu.udistrital.chibchaweb.mod01.dominio.Cliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.Direccion;
import co.edu.udistrital.chibchaweb.mod01.dominio.AutorizacionTratamientoDatos;
import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import co.edu.udistrital.chibchaweb.mod01.dominio.RepositorioCliente;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaCredito;
import co.edu.udistrital.chibchaweb.mod01.dominio.TarjetaVisa;
import co.edu.udistrital.chibchaweb.mod01.dominio.TipoDocumento;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pruebastarjeta;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
@Transactional
class PersistenciaTarjetaTest {

    private static final String NUMERO = "4111111111111111";

    @Autowired
    private RepositorioCliente repositorioCliente;

    @Autowired
    private JdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private ConvertidorNumeroTarjeta convertidor;

    @Test
    void elNumeroSeGuardaCifradoYSeRecuperaCompleto() {
        int anio = LocalDate.now(ZoneOffset.UTC).getYear() + 2;
        Cliente cliente = new Cliente(TipoDocumento.CC, "9988776655", "Laura", "Gomez", "laura@correo.co", "+573001234567",
                new Direccion("Carrera 7 # 40-62", "Bogota", "Cundinamarca", "110111", "CO"),
                new TarjetaVisa(NUMERO, "LAURA GOMEZ", 12, anio),
                new AutorizacionTratamientoDatos("2026.1", FechaHora.ahora()));
        Cliente guardado = repositorioCliente.guardar(cliente);
        entityManager.flush();
        entityManager.clear();

        String almacenado = jdbc.queryForObject("select numero from medio_pago where id_titular = ?", String.class, guardado.getId());
        String tipo = jdbc.queryForObject("select tipo from medio_pago where id_titular = ?", String.class, guardado.getId());
        assertEquals("VISA", tipo);
        assertTrue(almacenado.startsWith("AES-256-GCM:clave-2026-01:"));
        assertFalse(almacenado.contains(NUMERO));
        assertFalse(almacenado.contains("1111"));
        assertEquals(NUMERO, convertidor.descifrar(almacenado));

        Cliente recuperado = repositorioCliente.buscarPorId(guardado.getId()).orElseThrow();
        TarjetaCredito tarjeta = assertInstanceOf(TarjetaVisa.class, recuperado.getMediosPago().get(0));
        assertTrue(tarjeta.esValido());
        assertEquals("**** 1111", tarjeta.obtenerNumeroEnmascarado());
    }

    @Test
    void laColumnaNumeroTieneElLargoYLaNulabilidadDelEsquema() {
        Integer largo = jdbc.queryForObject("select character_maximum_length from information_schema.columns where table_name = ? and column_name = ?", Integer.class, "MEDIO_PAGO", "NUMERO");
        String anulable = jdbc.queryForObject("select is_nullable from information_schema.columns where table_name = ? and column_name = ?", String.class, "MEDIO_PAGO", "NUMERO");
        assertEquals(512, largo);
        assertEquals("NO", anulable);
    }

    @Test
    void cifradoConIvAleatorioNoRepiteElTexto() {
        assertFalse(convertidor.cifrar(NUMERO).equals(convertidor.cifrar(NUMERO)));
    }
}
