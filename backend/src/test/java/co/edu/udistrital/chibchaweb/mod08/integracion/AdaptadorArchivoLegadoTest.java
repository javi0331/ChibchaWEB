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
                + "DESCONOCIDO;X-1;a=b\n"
                + "SOLOUNCAMPO\n"
                + "CLIENTE;CLI-2;sinigual\n"
                + "CLIENTE;CLI-3;a=1;A=2\n"
                + "CLIENTE;;a=1\n"
                + "CLIENTE;CLI-4;a=\u0001\n"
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
        byte[] malo = new byte[] {'C', 'L', 'I', 'E', 'N', 'T', 'E', ';', 'X', ';', 'a', '=', (byte) 0xC3, (byte) 0x28, '\n'};
        byte[] bueno = "CLIENTE;Y;a=b\n".getBytes(StandardCharsets.UTF_8);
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
        escribir("e.csv", "CLIENTE;X;a=" + "z".repeat(500) + "\nCLIENTE;Y;a=b\n");
        FuenteDatosLegados.ResultadoLectura resultado = adaptador().leerConRechazos("e.csv");
        assertEquals(1, resultado.registros().size());
        assertEquals(1, resultado.rechazadas().size());
        assertEquals(2, resultado.registros().get(0).getNumeroLinea());
    }

    @Test
    void neutralizaFormulasSinRomperNumerosNiFechas() throws IOException {
        escribir("f.csv", "CLIENTE;CLI-1;nombres==HYPERLINK(\"http://x\");a=+cmd|calc;b=@SUM(A1);c=-2+3;"
                + "d=-5;e=+573001112233;f=2026-10-20;g=3,5;h=2026-10-20T10:00:00Z;i=normal\n");
        RegistroLegado r = adaptador().leer("f.csv").get(0);
        assertEquals("'=HYPERLINK(\"http://x\")", r.obtenerCampo("nombres").orElseThrow());
        assertEquals("'+cmd|calc", r.obtenerCampo("a").orElseThrow());
        assertEquals("'@SUM(A1)", r.obtenerCampo("b").orElseThrow());
        assertEquals("'-2+3", r.obtenerCampo("c").orElseThrow());
        assertEquals("-5", r.obtenerCampo("d").orElseThrow());
        assertEquals("+573001112233", r.obtenerCampo("e").orElseThrow());
        assertEquals("2026-10-20", r.obtenerCampo("f").orElseThrow());
        assertEquals("3,5", r.obtenerCampo("g").orElseThrow());
        assertEquals("2026-10-20T10:00:00Z", r.obtenerCampo("h").orElseThrow());
        assertEquals("normal", r.obtenerCampo("i").orElseThrow());
    }

    @Test
    void neutralizaFormulasEnLaClaveLegada() throws IOException {
        escribir("g.csv", "CLIENTE;=cmd();a=b\n");
        assertEquals("'=cmd()", adaptador().leer("g.csv").get(0).getClaveLegada());
    }

    @Test
    void rechazaPathTraversalYRutasAbsolutas() throws IOException {
        Files.writeString(raiz.resolve("secreto.csv"), "CLIENTE;X;a=b\n");
        escribir("ok.csv", "CLIENTE;X;a=b\n");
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
        Path fuera = Files.writeString(raiz.resolve("fuera.csv"), "CLIENTE;X;a=b\n");
        try {
            Files.createSymbolicLink(carpeta.resolve("enlace.csv"), fuera);
        } catch (IOException | UnsupportedOperationException e) {
            assumeTrue(false, "El sistema no permite crear enlaces simbólicos.");
        }
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador().leer("enlace.csv"));
    }

    @Test
    void respetaElLimiteDeTamanoYDeLineas() throws IOException {
        escribir("grande.csv", "CLIENTE;X;a=" + "b".repeat(150) + "\n");
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador(100, 100).leer("grande.csv"));
        escribir("lineas.csv", "CLIENTE;A;a=b\nCLIENTE;B;a=b\nCLIENTE;C;a=b\n");
        assertThrows(ArchivoLegadoInvalido.class, () -> adaptador(10_000, 2).leer("lineas.csv"));
        assertEquals(3, adaptador(10_000, 3).leer("lineas.csv").size());
    }

    @Test
    void archivoVacioNoDevuelveRegistrosYSeCierraElFlujo() throws IOException {
        escribir("vacio.csv", "");
        AdaptadorArchivoLegado adaptador = adaptador();
        assertTrue(adaptador.leer("vacio.csv").isEmpty());
        escribir("bom.csv", "﻿CLIENTE;A;a=b\n");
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
