package co.edu.udistrital.chibchaweb.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pruebaslimitador;DB_CLOSE_DELAY=-1",
        "chibchaweb.argon2.iteraciones=1",
        "chibchaweb.argon2.memoria-kb=64",
        "chibchaweb.limite.login-ip-por-minuto=10",
        "chibchaweb.limite.login-ip-correo-por-15-minutos=5",
        "chibchaweb.limite.recuperacion-ip-por-minuto=5",
        "chibchaweb.limite.recuperacion-correo-por-minuto=1",
        "chibchaweb.limite.restablecer-ip-por-minuto=10",
        "chibchaweb.limite.registro-ip-por-hora=5"})
@ActiveProfiles("h2")
@AutoConfigureMockMvc
class LimitadorPeticionesTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private LimitadorPeticiones limitador;

    private ResultActions enviar(String ruta, String ip, Map<String, Object> cuerpo) throws Exception {
        return mvc.perform(post(ruta).header("X-Forwarded-For", ip).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(cuerpo)));
    }

    private ResultActions login(String ip, String correo) throws Exception {
        return enviar("/api/auth/login", ip, Map.of("correo", correo, "contrasenia", "Equivocada2026"));
    }

    @Test
    void elLoginSeLimitaPorIpYPorParIpCorreo() throws Exception {
        for (int i = 0; i < 5; i++) {
            login("10.1.0.1", "uno@correo.co").andExpect(status().isUnauthorized());
        }
        login("10.1.0.1", "uno@correo.co").andExpect(status().isTooManyRequests());
        login("10.1.0.1", "dos@correo.co").andExpect(status().isUnauthorized());
        login("10.1.0.2", "uno@correo.co").andExpect(status().isUnauthorized());
        for (int i = 0; i < 4; i++) {
            login("10.1.0.3", "c" + i + "@correo.co").andExpect(status().isUnauthorized());
        }
        for (int i = 4; i < 10; i++) {
            login("10.1.0.3", "c" + i + "@correo.co");
        }
        login("10.1.0.3", "otro@correo.co").andExpect(status().isTooManyRequests());
    }

    @Test
    void laRecuperacionSeLimitaPorCorreoYPorIp() throws Exception {
        enviar("/api/auth/recuperacion", "10.2.0.1", Map.of("nombreUsuario", "a@correo.co")).andExpect(status().isOk());
        enviar("/api/auth/recuperacion", "10.2.0.2", Map.of("nombreUsuario", "a@correo.co"))
                .andExpect(status().isTooManyRequests());
        for (int i = 0; i < 4; i++) {
            enviar("/api/auth/recuperacion", "10.2.0.3", Map.of("nombreUsuario", "b" + i + "@correo.co"))
                    .andExpect(status().isOk());
        }
        enviar("/api/auth/recuperacion", "10.2.0.3", Map.of("nombreUsuario", "z@correo.co"))
                .andExpect(status().isOk());
        enviar("/api/auth/recuperacion", "10.2.0.3", Map.of("nombreUsuario", "y@correo.co"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void restablecerSeLimitaPorIp() throws Exception {
        for (int i = 0; i < 10; i++) {
            enviar("/api/auth/restablecer", "10.3.0.1", Map.of("token", "x", "nuevaContrasenia", "Renovada2027ok"))
                    .andExpect(status().isBadRequest());
        }
        enviar("/api/auth/restablecer", "10.3.0.1", Map.of("token", "x", "nuevaContrasenia", "Renovada2027ok"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void elRegistroSeLimitaPorIpACincoPorHora() {
        MockHttpServletRequest uno = new MockHttpServletRequest();
        uno.setRemoteAddr("198.51.100.10");
        MockHttpServletRequest otro = new MockHttpServletRequest();
        otro.setRemoteAddr("198.51.100.11");
        for (int i = 0; i < 5; i++) {
            limitador.exigirRegistro(uno);
        }
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> limitador.exigirRegistro(uno));
        assertEquals(429, e.getStatusCode().value());
        limitador.exigirRegistro(otro);
    }

    @Test
    void laIpSoloTomaLaCabeceraReenviadaSiLaOrigenEsLoopback() {
        MockHttpServletRequest local = new MockHttpServletRequest();
        local.setRemoteAddr("127.0.0.1");
        local.addHeader("X-Forwarded-For", "9.9.9.9, 203.0.113.7");
        assertEquals("203.0.113.7", LimitadorPeticiones.direccion(local));
        MockHttpServletRequest externa = new MockHttpServletRequest();
        externa.setRemoteAddr("198.51.100.4");
        externa.addHeader("X-Forwarded-For", "203.0.113.7");
        assertEquals("198.51.100.4", LimitadorPeticiones.direccion(externa));
        MockHttpServletRequest sinCabecera = new MockHttpServletRequest();
        sinCabecera.setRemoteAddr("0:0:0:0:0:0:0:1");
        assertEquals("0:0:0:0:0:0:0:1", LimitadorPeticiones.direccion(sinCabecera));
    }

    @Test
    void elSemaforoDelHashRechazaConLosPermisosAgotados() throws Exception {
        int permisos = 8;
        CountDownLatch dentro = new CountDownLatch(permisos);
        CountDownLatch salida = new CountDownLatch(1);
        AtomicInteger activos = new AtomicInteger();
        Thread[] hilos = new Thread[permisos];
        for (int i = 0; i < permisos; i++) {
            hilos[i] = new Thread(() -> limitador.conPermisoHash(() -> {
                activos.incrementAndGet();
                dentro.countDown();
                try {
                    salida.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return null;
            }));
            hilos[i].start();
        }
        dentro.await();
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> limitador.conPermisoHash(() -> 1));
        assertEquals(429, e.getStatusCode().value());
        salida.countDown();
        for (Thread hilo : hilos) {
            hilo.join();
        }
        assertEquals(permisos, activos.get());
        assertTrue(limitador.conPermisoHash(() -> true));
    }
}
