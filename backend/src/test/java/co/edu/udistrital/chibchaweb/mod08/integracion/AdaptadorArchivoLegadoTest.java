package co.edu.udistrital.chibchaweb.mod08.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import co.edu.udistrital.chibchaweb.mod08.dominio.RegistroLegado;
import co.edu.udistrital.chibchaweb.mod08.dominio.TipoRegistroLegado;
import co.edu.udistrital.chibchaweb.mod08.externo.ExportacionSistemaLegado;
import co.edu.udistrital.chibchaweb.mod08.externo.ExportacionSistemaLegado.ArchivoLegadoInvalido;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AdaptadorArchivoLegadoTest {

    @TempDir
    Path raiz;

    private Path carpeta;

    @BeforeEach
    void preparar() throws IOException {
        carpeta = Files.createDirectory(raiz.resolve("entrada"));
    }

    private AdaptadorArchivoLegado adaptador(long bytes, int lineas) {
        return new AdaptadorArchivoLegado(new ExportacionSistemaLegado(carpeta.toString(), bytes, lineas, 200), ";", "UTF-8");
    }

    private AdaptadorArchivoLegado adaptador() {
        return adaptador(10_000, 100);
    }

    private void escribir(String nombre, String contenido) throws IOException {
        Files.writeString(carpeta.resolve(nombre), contenido, StandardCharsets.UTF_8);
    }

    @Test
    void leeUnRegistroPorLineaConTipoClaveYContenido() throws IOException {
        escribir("a.csv", "CLIENTE;CLI-1;nombres=Martha Lucía;correo=martha@correo.co\r\n"
                + "\r\n"
                + "sitio_web;SIT-1;clienteLegado=CLI-1;nombre=celyartesanias\n"
                + "MEDIO_PAGO;MED-1;numero=4111111111111111;mes=8;anio=2027");
        List<RegistroLegado> registros = adaptador().leer("a.csv");
        assertEquals(3, registros.size());
        assertEquals(TipoRegistroLegado.CLIENTE, registros.get(0).getTipo());
        assertEquals("CLI-1", registros.get(0).getClaveLegada());
        assertEquals(1, registros.get(0).getNumeroLinea());
        assertEquals("Martha Lucía", registros.get(0).obtenerCampo("nombres").orElseThrow());
        assertEquals(3, registros.get(1).getNumeroLinea());
        assertEquals(TipoRegistroLegado.SITIO_WEB, registros.get(1).getTipo());
        assertEquals(4, registros.get(2).getNumeroLinea());
    }

    @Test
    void lineasMalformadasNoAbortanYSeReportan() throws IOException {
        escribir("b.csv", "CLIENTE;CLI-1;nombres=Ana\n"
                + "DESCONOCIDO;X-1;nombres=b\n"
                + "SOLOUNCAMPO\n"
                + "CLIENTE;CLI-2;sinigual\n"
                + "CLIENTE;CLI-3;nombres=1;NOMBRES=2\n"
                + "CLIENTE;;nombres=1\n"
                + "CLIENTE;CLI-4;nombres=\u0001\n"
                + "DOMINIO;DOM-1;sitioLegado=CLI-1\n");
        FuenteDatosLegados.ResultadoLectura resultado = adaptador().leerConRechazos("b.csv");
        assertEquals(2, resultado.registros().size());
        assertEquals(6, resultado.rechazadas().size());
        assertEquals(List.of(2, 3, 4, 5, 6, 7), resultado.rechazadas().stream().map(r -> r.numeroLinea()).toList());
        assertEquals(8, resultado.registros().get(1).getNumeroLinea());
        assertTrue(resultado.rechazadas().stream().noneMatch(r -> r.motivo().contains("sinigual")));
    }

    @Test
    void rechazaCaracterReservadoSiElSeparadorEsOtro() throws IOException {
        escribir("c.csv", "CLIENTE|CLI-1|nombres=a;b\nCLIENTE|CLI-2|nombres=ok\n");
        AdaptadorArchivoLegado conBarra = new AdaptadorArchivoLegado(
                new ExportacionSistemaLegado(carpeta.toString(), 10_000L, 100, 200), "|", "UTF-8");
        FuenteDatosLegados.ResultadoLectura resultado = conBarra.leerConRechazos("c.csv");
        assertEquals(1, resultado.registros().size());
        assertEquals(1, resultado.rechazadas().size());
    }

    @Test
    void utf8InvalidoRechazaSoloEsaLinea() throws IOException {
        byte[] malo = new byte[] {'C', 'L', 'I', 'E', 'N', 'T', 'E', ';', 'X', ';', 'n', '=', (byte) 0xC3, (byte) 0x28, '\n'};
        byte[] bueno = "CLIENTE;Y;nombres=b\n".getBytes(StandardCharsets.UTF_8);
        byte[] todo = new byte[malo.length + bueno.length];
        System.arraycopy(malo, 0, todo, 0, malo.length);
        System.arraycopy(bueno, 0, todo, malo.length, bueno.length);
        Files.write(carpeta.resolve("d.csv"), todo);
        FuenteDatosLegados.ResultadoLectura resultado = adaptador().leerConRechazos("d.csv");
        assertEquals(1, resultado.registros().size());
        assertEquals("Y", resultado.registros().get(0).getClaveLegada());
        assertEquals(1, resultado.rechazadas().size());
        assertTrue(resultado.rechazadas().get(0).motivo().contains("UTF-8"));
    }

    @Test
    void lineaDemasiadoLargaSeRechazaSinAbortar() throws IOException {
        escribir("e.csv", "CLIENTE;X;nombres=" + "z".repeat(500) + "\nCLIENTE;Y;nombres=b\n");
        FuenteDatosLegados.ResultadoLectura resultado = adaptador().leerConRechazos("e.csv");
        assertEquals(1, resultado.registros().size());
        assertEquals(1, resultado.rechazadas().size());
        assertEquals(2, resultado.registros().get(0).getNumeroLinea());
    }

    @Test
    void neutralizaFormulasSinRomperNumerosFechasNiTelefonos() throws IOException {
        escribir("f.csv", "CLIENTE;CLI-1;nombres==HYPERLINK(\"http://x\");apellidos=+cmd|calc;direccion=@SUM(A1);ciudad=-2+3\n"
                + "CLIENTE;CLI-7;region=-5;telefono=+573001112233;versionPolitica=2026-10-20;codigoPostal=3,5;"
                + "fechaAutorizacion=2026-10-20T10:00:00Z;pais=normal\n"
                + "CLIENTE;CLI-2;telefono=+57 300 111 2233\n"
                + "CLIENTE;CLI-3;telefono=+1 (234) 567-8900\n"
                + "CLIENTE;CLI-4;telefono=-57-300-1112233\n"
                + "CLIENTE;CLI-5;telefono=+57 300+cmd\n"
                + "CLIENTE;CLI-6;telefono=+cmd 300\n");
        List<RegistroLegado> registros = adaptador().leer("f.csv");
        RegistroLegado r = registros.get(0);
        RegistroLegado s = registros.get(1);
        assertEquals("'=HYPERLINK(\"http://x\")", r.obtenerCampo("nombres").orElseThrow());
        assertEquals("'+cmd|calc", r.obtenerCampo("apellidos").orElseThrow());
        assertEquals("'@SUM(A1)", r.obtenerCampo("direccion").orElseThrow());
        assertEquals("'-2+3", r.obtenerCampo("ciudad").orElseThrow());
        assertEquals("-5", s.obtenerCampo("region").orElseThrow());
        assertEquals("+573001112233", s.obtenerCampo("telefono").orElseThrow());
        assertEquals("2026-10-20", s.obtenerCampo("versionPolitica").orElseThrow());
        assertEquals("3,5", s.obtenerCampo("codigoPostal").orElseThrow());
        assertEquals("2026-10-20T10:00:00Z", s.obtenerCampo("fechaAutorizacion").orElseThrow());
        assertEquals("normal", s.obtenerCampo("pais").orElseThrow());
        assertEquals("+57 300 111 2233", registros.get(2).obtenerCampo("telefono").orElseThrow());
        assertEquals("+1 (234) 567-8900", registros.get(3).obtenerCampo("telefono").orElseThrow());
        assertEquals("-57-300-1112233", registros.get(4).obtenerCampo("telefono").orElseThrow());
        assertEquals("'+57 300+cmd", registros.get(5).obtenerCampo("telefono").orElseThrow());
        assertEquals("'+cmd 300", registros.get(6).obtenerCampo("telefono").orElseThrow());
    }

    @Test
    void rechazaLosCamposQueNoSonDelTipoSinVolcarSuValor() throws IOException {
        escribir("h.csv", "MEDIO_PAGO;MED-1;clienteLegado=CLI-1;franquicia=VISA;numero=4111111111111111;cvv=123;mes=8;anio=2030\n"
                + "MEDIO_PAGO;MED-2;clienteLegado=CLI-1;franquicia=VISA;pan=5555555555554444\n"
                + "CLIENTE;CLI-1;nombres=Ana;tarjeta=4111111111111111\n"
                + "DOMINIO;DOM-1;sitioLegado=SIT-1;numero=4111111111111111\n"
                + "MEDIO_PAGO;MED-3;clienteLegado=CLI-1;franquicia=VISA;numero=4111111111111111;mes=8;anio=2030\n");
        FuenteDatosLegados.ResultadoLectura resultado = adaptador().leerConRechazos("h.csv");
        assertEquals(1, resultado.registros().size());
        assertEquals("MED-3", resultado.registros().get(0).getClaveLegada());
        assertEquals(List.of(1, 2, 3, 4), resultado.rechazadas().stream().map(r -> r.numeroLinea()).toList());
        for (FuenteDatosLegados.LineaRechazada rechazada : resultado.rechazadas()) {
            assertFalse(rechazada.motivo().contains("123"));
            assertFalse(rechazada.motivo().contains("4111"));
            assertFalse(rechazada.motivo().contains("5555"));
            assertFalse(rechazada.motivo().toLowerCase().contains("cvv"));
        }
        assertFalse(resultado.registros().toString().contains("cvv"));
    }

    @Test
    void neutralizaFormulasEnLaClaveLegada() throws IOException {
        escribir("g.csv", "CLIENTE;=cmd();nombres=b\n");
        assertEquals("'=cmd()", adaptador().leer("g.csv").get(0).getClaveLegada());
    }

    @Test
    void rechazaPathTraversalYRutasAbsolutas() throws IOException {
        Files.writeString(raiz.resolve("secreto.csv"), "CLIENTE;X;nombres=b\n");
        escribir("ok.csv", "CLIENTE;X;nombres=b\n");
        AdaptadorArchivoLegado adaptador = adaptador();
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador.leer("../secreto.csv"));
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador.leer("sub/../../secreto.csv"));
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador.leer(raiz.resolve("secreto.csv").toString()));
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador.leer("..\\secreto.csv"));
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador.leer("ok.csv\0.txt"));
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador.leer(""));
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador.leer(null));
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador.leer("noexiste.csv"));
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador.leer("."));
        assertEquals(1, adaptador.leer("ok.csv").size());
    }

    @Test
    void rechazaEnlacesSimbolicosHaciaFueraDeLaCarpeta() throws IOException {
        Path fuera = Files.writeString(raiz.resolve("fuera.csv"), "CLIENTE;X;nombres=b\n");
        try {
            Files.createSymbolicLink(carpeta.resolve("enlace.csv"), fuera);
        } catch (IOException | UnsupportedOperationException e) {
            assumeTrue(false, "El sistema no permite crear enlaces simbólicos.");
        }
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador().leer("enlace.csv"));
    }

    @Test
    void respetaElLimiteDeTamanoYDeLineas() throws IOException {
        escribir("grande.csv", "CLIENTE;X;nombres=" + "b".repeat(150) + "\n");
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador(100, 100).leer("grande.csv"));
        escribir("lineas.csv", "CLIENTE;A;nombres=b\nCLIENTE;B;nombres=b\nCLIENTE;C;nombres=b\n");
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador(10_000, 2).leer("lineas.csv"));
        assertEquals(3, adaptador(10_000, 3).leer("lineas.csv").size());
    }

    @Test
    void archivoVacioNoDevuelveRegistrosYSeCierraElFlujo() throws IOException {
        escribir("vacio.csv", "");
        AdaptadorArchivoLegado adaptador = adaptador();
        assertTrue(adaptador.leer("vacio.csv").isEmpty());
        escribir("bom.csv", "﻿CLIENTE;A;nombres=b\n");
        assertEquals(1, adaptador.leer("bom.csv").size());
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador.leer("noexiste.csv"));
        assertFalse(adaptador.leer("bom.csv").isEmpty());
    }

    @Test
    void elMensajeDeErrorNoRevelaLaRutaDelServidor() {
        ArchivoLegadoInvalido error = assertThrows(ArchivoLegadoInvalido.class, () -> adaptador().leer("../x.csv"));
        assertFalse(error.getMessage().contains(raiz.toString()));
    }
}
