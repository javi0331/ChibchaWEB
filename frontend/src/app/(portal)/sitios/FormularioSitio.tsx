"use client";

import { useState, type FormEvent } from "react";
import { Icono } from "@/components/Icono";
import { ErrorApi } from "@/lib/api";
import { formatearFecha } from "@/lib/dominios";
import {
  darDeBajaSitio,
  formatearMonto,
  modificarSitio,
  registrarSitio,
  type Catalogo,
  type Plataforma,
  type SitioCliente,
} from "@/lib/clientes";
import styles from "./sitios.module.css";

interface PropiedadesFormularioSitio {
  catalogo: Catalogo;
  sitio: SitioCliente | null;
  alGuardar: (sitio: SitioCliente) => void;
  alDarDeBaja: (ultimoSitio: boolean) => void;
  alCancelar: () => void;
}

export function FormularioSitio({ catalogo, sitio, alGuardar, alDarDeBaja, alCancelar }: PropiedadesFormularioSitio) {
  const paqueteInicial = catalogo.paquetes.find((p) => p.nombre === sitio?.paquete) ?? catalogo.paquetes[0];
  const planInicial = catalogo.planes.find((p) => p.nombre === sitio?.plan) ?? catalogo.planes[0];
  const [nombre, setNombre] = useState(sitio?.nombre ?? "");
  const [idPaquete, setIdPaquete] = useState<number | "">(paqueteInicial?.id ?? "");
  const [idPlan, setIdPlan] = useState<number | "">(planInicial?.id ?? "");
  const [plataforma, setPlataforma] = useState<Plataforma>(sitio?.plataforma ?? "UNIX");
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const [confirmandoBaja, setConfirmandoBaja] = useState(false);

  const edicion = sitio !== null;
  const bloqueado = edicion && sitio.estado === "DADO_DE_BAJA";
  const tarifa = catalogo.paquetes
    .find((p) => p.id === idPaquete)
    ?.tarifas.find((t) => t.idPlan === idPlan);

  async function guardar(evento: FormEvent) {
    evento.preventDefault();
    setError(null);
    setExito(null);
    if (!edicion && nombre.trim() === "") {
      setError("Escribe el nombre del sitio.");
      return;
    }
    if (idPaquete === "" || idPlan === "") {
      setError("Elige el paquete y el plan de pago.");
      return;
    }
    setEnviando(true);
    try {
      const guardado = edicion
        ? await modificarSitio(sitio.id, { plataforma, idPaquete, idPlan })
        : await registrarSitio({ nombre: nombre.trim(), plataforma, idPaquete, idPlan });
      setExito(edicion ? "Cambios guardados." : "Sitio web creado.");
      alGuardar(guardado);
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No pudimos guardar el sitio web.");
    } finally {
      setEnviando(false);
    }
  }

  async function darDeBaja() {
    if (!sitio) return;
    setError(null);
    setEnviando(true);
    try {
      const respuesta = await darDeBajaSitio(sitio.id);
      setConfirmandoBaja(false);
      alDarDeBaja(respuesta.ultimoSitio);
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No pudimos dar de baja el sitio web.");
      setConfirmandoBaja(false);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section className={styles.tarjeta}>
      <div className={styles.cabecera}>
        <div>
          <h2>{edicion ? `Editar sitio: ${sitio.nombre}` : "Nuevo sitio web"}</h2>
          {edicion && <p>Contratado el {formatearFecha(sitio.fechaContratacion)}</p>}
        </div>
      </div>

      <form className={styles.formulario} onSubmit={guardar} noValidate>
        <div className={styles.campo}>
          <label htmlFor="nombreSitio">Nombre del sitio *</label>
          <input
            id="nombreSitio"
            type="text"
            value={nombre}
            onChange={(e) => setNombre(e.target.value)}
            disabled={edicion || enviando}
            autoComplete="off"
          />
        </div>
        <div className={styles.campo}>
          <label htmlFor="paqueteSitio">Paquete de hosting *</label>
          <select
            id="paqueteSitio"
            value={idPaquete}
            onChange={(e) => setIdPaquete(Number(e.target.value))}
            disabled={bloqueado || enviando}
          >
            {catalogo.paquetes.map((p) => (
              <option key={p.id} value={p.id}>
                {p.nombre}
              </option>
            ))}
          </select>
        </div>
        <div className={styles.campo}>
          <label htmlFor="planSitio">Plan de pago *</label>
          <select
            id="planSitio"
            value={idPlan}
            onChange={(e) => setIdPlan(Number(e.target.value))}
            disabled={bloqueado || enviando}
          >
            {catalogo.planes.map((p) => (
              <option key={p.id} value={p.id}>
                {p.nombre} ({p.mesesPeriodo} {p.mesesPeriodo === 1 ? "mes" : "meses"})
              </option>
            ))}
          </select>
        </div>
        <fieldset className={styles.campo}>
          <legend>Plataforma *</legend>
          <div className={styles.opciones}>
            {(["UNIX", "WINDOWS"] as const).map((valor) => (
              <label key={valor}>
                <input
                  type="radio"
                  name="plataforma"
                  value={valor}
                  checked={plataforma === valor}
                  onChange={() => setPlataforma(valor)}
                  disabled={bloqueado || enviando}
                />
                {valor === "UNIX" ? "Unix" : "Windows"}
              </label>
            ))}
          </div>
        </fieldset>

        <div className={styles.valor}>
          <span>Valor por periodo</span>
          <strong>{tarifa ? formatearMonto(tarifa.monto, tarifa.moneda) : "—"}</strong>
          {edicion && <span>Próximo cobro {formatearFecha(sitio.fechaProximoCobro)}</span>}
        </div>

        {error && (
          <div className={styles.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={18} />
            <span>{error}</span>
          </div>
        )}
        {exito && (
          <div className={styles.alertaExito} role="status">
            <span>{exito}</span>
          </div>
        )}

        {confirmandoBaja ? (
          <div className={styles.confirmacion} role="alertdialog" aria-label="Confirmar baja">
            <strong>¿Dar de baja el sitio {sitio?.nombre}?</strong>
            <span>Se conserva su historial. Esta acción no se puede deshacer desde el portal.</span>
            <div className={styles.acciones}>
              <button type="button" className={styles.secundario} onClick={() => setConfirmandoBaja(false)} disabled={enviando}>
                Cancelar
              </button>
              <button type="button" className={styles.peligroLleno} onClick={darDeBaja} disabled={enviando}>
                {enviando ? "Procesando…" : "Sí, dar de baja"}
              </button>
            </div>
          </div>
        ) : (
          <div className={styles.acciones}>
            <button type="button" className={styles.secundario} onClick={alCancelar} disabled={enviando}>
              Cerrar
            </button>
            {edicion && !bloqueado && (
              <button type="button" className={styles.peligro} onClick={() => setConfirmandoBaja(true)} disabled={enviando}>
                Dar de baja
              </button>
            )}
            {!bloqueado && (
              <button type="submit" className={styles.primario} disabled={enviando}>
                {enviando ? "Guardando…" : edicion ? "Guardar cambios" : "Crear sitio"}
              </button>
            )}
          </div>
        )}
      </form>
    </section>
  );
}
