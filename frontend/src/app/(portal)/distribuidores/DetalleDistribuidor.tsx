"use client";

import { useEffect, useState, type FormEvent } from "react";
import { Icono } from "@/components/Icono";
import { llamarApi } from "@/lib/api";
import { formatearTelefono } from "@/lib/dominios";
import {
  ETIQUETA_CATEGORIA,
  mensajeDeError,
  type RespuestaReclasificacion,
  type VistaDistribuidor,
} from "@/lib/gestion";
import styles from "../gestion.module.css";

interface PropiedadesDetalle {
  id: number;
  alCambiar: () => void;
}

interface Aviso {
  tipo: "exito" | "error";
  texto: string;
}

export function DetalleDistribuidor({ id, alCambiar }: PropiedadesDetalle) {
  const [distribuidor, setDistribuidor] = useState<VistaDistribuidor | null>(null);
  const [errorCarga, setErrorCarga] = useState<string | null>(null);
  const [idCliente, setIdCliente] = useState("");
  const [trabajando, setTrabajando] = useState(false);
  const [aviso, setAviso] = useState<Aviso | null>(null);

  useEffect(() => {
    let vigente = true;
    llamarApi<VistaDistribuidor>(`/distribuidores/${id}`)
      .then((d) => {
        if (!vigente) return;
        setDistribuidor(d);
        setErrorCarga(null);
      })
      .catch((e) => {
        if (vigente) setErrorCarga(mensajeDeError(e, "No pudimos cargar el distribuidor."));
      });
    return () => {
      vigente = false;
    };
  }, [id]);

  async function asociar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setAviso(null);
    const numero = Number(idCliente);
    if (!Number.isInteger(numero) || numero <= 0) {
      setAviso({ tipo: "error", texto: "Escribe el número de cliente, un entero positivo." });
      return;
    }
    setTrabajando(true);
    try {
      const actualizado = await llamarApi<VistaDistribuidor>(`/distribuidores/${id}/clientes`, {
        method: "POST",
        body: JSON.stringify({ idCliente: numero }),
      });
      setDistribuidor(actualizado);
      setIdCliente("");
      setAviso({ tipo: "exito", texto: `Asociamos al cliente ${numero} a la cartera.` });
      alCambiar();
    } catch (e) {
      setAviso({ tipo: "error", texto: mensajeDeError(e, "No pudimos asociar al cliente.") });
    } finally {
      setTrabajando(false);
    }
  }

  async function reclasificar() {
    setAviso(null);
    setTrabajando(true);
    try {
      const respuesta = await llamarApi<RespuestaReclasificacion>(`/distribuidores/${id}/reclasificacion`, {
        method: "POST",
      });
      setDistribuidor(respuesta.distribuidor);
      setAviso({
        tipo: "exito",
        texto: respuesta.cambio
          ? `La categoría cambió a ${ETIQUETA_CATEGORIA[respuesta.distribuidor.categoria]}.`
          : "La categoría se mantiene: no cambió con los dominios activos actuales.",
      });
      alCambiar();
    } catch (e) {
      setAviso({ tipo: "error", texto: mensajeDeError(e, "No pudimos reclasificar al distribuidor.") });
    } finally {
      setTrabajando(false);
    }
  }

  if (errorCarga) {
    return (
      <div className={styles.alertaError} role="alert">
        <Icono nombre="alerta" tamanio={20} />
        <span>{errorCarga}</span>
      </div>
    );
  }
  if (!distribuidor || distribuidor.id !== id) return <p className={styles.vacio}>Cargando detalle…</p>;

  return (
    <div className={styles.formulario}>
      <h3 className={styles.subtitulo}>{distribuidor.razonSocial}</h3>
      <dl className={styles.datos}>
        <dt>Categoría</dt>
        <dd>
          <span
            className={`${styles.insignia} ${distribuidor.categoria === "PREMIUM" ? styles.insigniaAzul : ""}`}
          >
            {ETIQUETA_CATEGORIA[distribuidor.categoria]}
          </span>{" "}
          desde {distribuidor.fechaVigenciaCategoria}
        </dd>
        <dt>Clientes en cartera</dt>
        <dd>{distribuidor.totalClientes ?? "—"}</dd>
        <dt>Dominios activos</dt>
        <dd>{distribuidor.totalDominiosActivos ?? "—"}</dd>
        <dt>Contacto</dt>
        <dd>
          {distribuidor.nombreContacto} · {distribuidor.correo} · {formatearTelefono(distribuidor.telefono)}
        </dd>
        <dt>Ubicación</dt>
        <dd>
          {distribuidor.ciudad} ({distribuidor.codigoPais})
        </dd>
        <dt>Beneficiario del cheque</dt>
        <dd>{distribuidor.beneficiarioCheque}</dd>
      </dl>

      <form onSubmit={asociar} className={styles.filtros} noValidate>
        <label className={styles.campo}>
          <span className={styles.etiqueta}>Asociar cliente (número)</span>
          <input
            type="text"
            inputMode="numeric"
            value={idCliente}
            onChange={(e) => setIdCliente(e.target.value.replace(/\D/g, ""))}
            maxLength={9}
            autoComplete="off"
          />
        </label>
        <button type="submit" className={styles.botonPrimario} disabled={trabajando}>
          Asociar cliente
        </button>
        <button type="button" className={styles.botonSecundario} disabled={trabajando} onClick={() => void reclasificar()}>
          Reclasificar
        </button>
      </form>

      {aviso && (
        <div className={aviso.tipo === "exito" ? styles.alertaExito : styles.alertaError} role="status">
          <Icono nombre={aviso.tipo === "exito" ? "informacion" : "alerta"} tamanio={20} />
          <span>{aviso.texto}</span>
        </div>
      )}
    </div>
  );
}
