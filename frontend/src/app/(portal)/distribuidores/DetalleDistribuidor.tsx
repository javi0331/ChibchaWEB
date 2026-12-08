"use client";

import { useEffect, useState, type FormEvent } from "react";
import { BuscadorPersona } from "@/components/BuscadorPersona";
import { Icono } from "@/components/Icono";
import { llamarApi } from "@/lib/api";
import { buscarClientes, type Candidato } from "@/lib/busqueda";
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
  const [cliente, setCliente] = useState<Candidato | null>(null);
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
    if (!cliente) {
      setAviso({ tipo: "error", texto: "Busca y elige el cliente que vas a asociar." });
      return;
    }
    setTrabajando(true);
    try {
      const actualizado = await llamarApi<VistaDistribuidor>(`/distribuidores/${id}/clientes`, {
        method: "POST",
        body: JSON.stringify({ idCliente: cliente.id }),
      });
      setDistribuidor(actualizado);
      setCliente(null);
      setAviso({ tipo: "exito", texto: `Asociamos a ${cliente.nombre} a la cartera.` });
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
        <div className={styles.campo}>
          <BuscadorPersona
            etiqueta="Asociar cliente"
            buscar={(texto) => buscarClientes(texto, { soloDirectos: "true", estado: "ACTIVO" })}
            elegido={cliente}
            alElegir={setCliente}
            ayuda="Solo aparecen clientes activos que no tienen distribuidor."
            sinResultados="No hay clientes directos activos con esa búsqueda."
          />
        </div>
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
