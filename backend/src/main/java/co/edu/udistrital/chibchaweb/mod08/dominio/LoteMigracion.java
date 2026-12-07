package co.edu.udistrital.chibchaweb.mod08.dominio;

import co.edu.udistrital.chibchaweb.mod01.dominio.FechaHora;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class LoteMigracion {

    private Integer id;

    private String nombreArchivoOrigen;

    private FechaHora fechaCarga;

    private EstadoLote estado = EstadoLote.CARGADO;

    private Integer totalLeidos = 0;

    private Integer totalConsolidados = 0;

    private Integer ultimoRegistroProcesado = 0;

    private FechaHora fechaConsolidacion;

    private List<RegistroLegado> registros = new ArrayList<>();

    private transient Map<String, RegistroLegado> indice;

    protected LoteMigracion() {
    }

    public LoteMigracion(String nombreArchivoOrigen, FechaHora fechaCarga) {
        if (nombreArchivoOrigen == null || nombreArchivoOrigen.isBlank() || nombreArchivoOrigen.length() > 255) {
            throw new IllegalArgumentException("El lote requiere el nombre del archivo de origen, de hasta 255 caracteres.");
        }
        if (fechaCarga == null) {
            throw new IllegalArgumentException("El lote requiere la fecha de carga.");
        }
        this.nombreArchivoOrigen = nombreArchivoOrigen;
        this.fechaCarga = fechaCarga;
    }

    public void agregarRegistro(RegistroLegado registro) {
        if (registro == null) {
            throw new IllegalArgumentException("Indica el registro que se agrega al lote.");
        }
        if (estado != EstadoLote.CARGADO) {
            throw new IllegalStateException("Solo se agregan registros a un lote CARGADO.");
        }
        boolean lineaRepetida = registros.stream()
                .anyMatch(existente -> existente.getNumeroLinea().equals(registro.getNumeroLinea()));
        if (lineaRepetida) {
            throw new IllegalArgumentException("El lote ya tiene un registro en la línea " + registro.getNumeroLinea() + ".");
        }
        registros.add(registro);
        indice = null;
        totalLeidos = totalLeidos + 1;
    }

    public List<RegistroLegado> obtenerRegistros(Clasificacion clasificacion) {
        return registros.stream().filter(registro -> registro.getClasificacion() == clasificacion).toList();
    }

    public List<RegistroLegado> obtenerRegistrosPendientes() {
        return registros.stream()
                .filter(registro -> registro.getNumeroLinea() > ultimoRegistroProcesado)
                .sorted(Comparator.comparing(RegistroLegado::getNumeroLinea))
                .toList();
    }

    public List<RegistroLegado> obtenerRegistrosPorConsolidar() {
        return registros.stream()
                .filter(registro -> registro.getClasificacion() == Clasificacion.CONFIABLE && !registro.getConsolidado())
                .sorted(Comparator.comparing(RegistroLegado::getNumeroLinea))
                .toList();
    }

    public Optional<RegistroLegado> buscarRegistro(TipoRegistroLegado tipo, String claveLegada) {
        if (indice == null) {
            Map<String, RegistroLegado> construido = new HashMap<>();
            for (RegistroLegado registro : registros) {
                construido.putIfAbsent(llave(registro.getTipo(), registro.getClaveLegada()), registro);
            }
            indice = construido;
        }
        return Optional.ofNullable(indice.get(llave(tipo, claveLegada)));
    }

    public void registrarAvance(Integer numeroLinea) {
        if (estado != EstadoLote.CARGADO) {
            throw new IllegalStateException("Solo se registra avance en un lote CARGADO.");
        }
        if (numeroLinea == null || numeroLinea < ultimoRegistroProcesado) {
            throw new IllegalArgumentException("El avance no puede retroceder de la línea " + ultimoRegistroProcesado + ".");
        }
        this.ultimoRegistroProcesado = numeroLinea;
    }

    public void marcarValidado() {
        if (estado != EstadoLote.CARGADO) {
            throw new IllegalStateException("Solo se valida un lote CARGADO.");
        }
        boolean sinClasificar = registros.stream()
                .anyMatch(registro -> registro.getClasificacion() == Clasificacion.SIN_VALIDAR);
        if (sinClasificar) {
            throw new IllegalStateException("Quedan registros sin clasificar en el lote.");
        }
        this.estado = EstadoLote.VALIDADO;
    }

    public void registrarConsolidacion(Integer totalConsolidados, FechaHora fecha) {
        if (estado == EstadoLote.CONSOLIDADO) {
            if (this.totalConsolidados.equals(totalConsolidados)) {
                return;
            }
            throw new IllegalStateException("El lote ya fue consolidado con otra cifra de control.");
        }
        if (estado != EstadoLote.VALIDADO) {
            throw new IllegalStateException("Solo se consolida un lote VALIDADO.");
        }
        if (fecha == null || totalConsolidados == null || totalConsolidados < 0) {
            throw new IllegalArgumentException("La consolidación requiere la cifra de salida y la fecha.");
        }
        long confiables = registros.stream()
                .filter(registro -> registro.getClasificacion() == Clasificacion.CONFIABLE).count();
        if (totalConsolidados > confiables) {
            throw new IllegalArgumentException("No se pueden consolidar más registros que los CONFIABLE del lote.");
        }
        this.totalConsolidados = totalConsolidados;
        this.fechaConsolidacion = fecha;
        this.estado = EstadoLote.CONSOLIDADO;
    }

    public Boolean cuadraControl() {
        return registros.size() == totalLeidos
                && totalLeidos == totalConsolidados + getTotalDudosos() + getTotalNoConfiables();
    }

    private static String llave(TipoRegistroLegado tipo, String claveLegada) {
        return tipo + "|" + claveLegada;
    }

    private Integer contar(Clasificacion clasificacion) {
        return (int) registros.stream().filter(registro -> registro.getClasificacion() == clasificacion).count();
    }

    public Integer getId() {
        return id;
    }

    public String getNombreArchivoOrigen() {
        return nombreArchivoOrigen;
    }

    public FechaHora getFechaCarga() {
        return fechaCarga;
    }

    public EstadoLote getEstado() {
        return estado;
    }

    public Integer getTotalLeidos() {
        return totalLeidos;
    }

    public Integer getTotalConfiables() {
        return contar(Clasificacion.CONFIABLE);
    }

    public Integer getTotalDudosos() {
        return contar(Clasificacion.DUDOSO);
    }

    public Integer getTotalNoConfiables() {
        return contar(Clasificacion.NO_CONFIABLE);
    }

    public Integer getTotalConsolidados() {
        return totalConsolidados;
    }

    public Integer getUltimoRegistroProcesado() {
        return ultimoRegistroProcesado;
    }

    public FechaHora getFechaConsolidacion() {
        return fechaConsolidacion;
    }

    public List<RegistroLegado> getRegistros() {
        return Collections.unmodifiableList(registros);
    }

    @Override
    public String toString() {
        return "LoteMigracion[id=" + id + ", archivo=" + nombreArchivoOrigen + ", estado=" + estado + "]";
    }
}
