package co.edu.udistrital.chibchaweb.mod01.dominio;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class PaqueteHosting {

    private Integer id;

    private String nombre;

    private Boolean activo;

    private String descripcion;

    private Map<PlanPago, Tarifa> tarifas = new LinkedHashMap<>();

    protected PaqueteHosting() {
    }

    public PaqueteHosting(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.activo = true;
    }

    public void modificar(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public void fijarTarifa(PlanPago plan, Dinero valor, Fecha fechaVigencia) {
        Optional<Tarifa> existente = obtenerTarifa(plan);
        if (existente.isPresent()) {
            existente.get().actualizarValor(valor, fechaVigencia);
        } else {
            Tarifa nueva = new Tarifa(valor, fechaVigencia);
            nueva.asignarPlan(plan);
            tarifas.put(plan, nueva);
        }
    }

    public Optional<Tarifa> obtenerTarifa(PlanPago plan) {
        return tarifas.entrySet().stream()
                .filter(entrada -> entrada.getKey() == plan
                        || (plan.getId() != null && plan.getId().equals(entrada.getKey().getId())))
                .map(Map.Entry::getValue)
                .findFirst();
    }

    public void desactivar() {
        this.activo = false;
    }

    public Map<PlanPago, Tarifa> getTarifas() {
        return Collections.unmodifiableMap(tarifas);
    }

    public Integer getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public Boolean getActivo() {
        return activo;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
