"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useSesion } from "@/components/ContextoSesion";
import { Icono } from "@/components/Icono";
import { InsigniaTono } from "@/components/InsigniaTono";
import { ErrorApi, llamarApi } from "@/lib/api";
import { formatearFechaHora } from "@/lib/dominios";
import { mensajeDeError } from "@/lib/gestion";
import { tieneAlgunRol } from "@/lib/sesion";
import {
  ETIQUETA_ESTADO_TICKET,
  ETIQUETA_PRIORIDAD,
  ETIQUETA_SEGUIMIENTO,
  MAXIMO_TEXTO_TICKET,
  TONO_ESTADO_TICKET,
  TONO_PRIORIDAD,
  type TipoSeguimiento,
  type VistaTicket,
} from "@/lib/tickets";
import gestion from "../../gestion.module.css";
import styles from "../tickets.module.css";

type Accion = "seguimiento" | "escalamiento" | "cierre";

function mensajeAccion(e: unknown, respaldo: string): string {
  if (e instanceof ErrorApi && e.estado === 403) return "Solo el agente asignado al ticket puede hacerlo.";
  if (e instanceof ErrorApi && e.estado === 404) return "No encontramos ese ticket.";
  if (e instanceof ErrorApi && e.estado === 409) return `${e.message} Actualizamos el ticket con su estado actual.`;
  return mensajeDeError(e, respaldo);
}

export default function PaginaDetalleTicket() {
  const sesion = useSesion();
  const params = useParams<{ id: string }>();
  const id = params.id;
  const esAgente = tieneAlgunRol(sesion, "AGENTE_SOPORTE");
  const esContratante = tieneAlgunRol(sesion, "CLIENTE", "CONTRATANTE", "DISTRIBUIDOR");
  const [ticket, setTicket] = useState<VistaTicket | null>(null);
  const [errorCarga, setErrorCarga] = useState<string | null>(null);
  const [accion, setAccion] = useState<Accion>("seguimiento");
  const [tipo, setTipo] = useState<Extract<TipoSeguimiento, "ACCION" | "COMUNICACION">>("ACCION");
  const [texto, setTexto] = useState("");
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);

  const cargar = useCallback(() => {
    return llamarApi<VistaTicket>(`/tickets/${id}`)
      .then((vista) => {
        setTicket(vista);
        setErrorCarga(null);
      })
      .catch((e) => {
        setTicket(null);
        setErrorCarga(
          e instanceof ErrorApi && e.estado === 404 ? "No encontramos ese ticket." : mensajeDeError(e, "No pudimos cargar el ticket."),
        );
      });
  }, [id]);

  useEffect(() => {
    void cargar();
  }, [cargar]);

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setError(null);
    setExito(null);
    if (!texto.trim()) {
      setError(
        accion === "escalamiento" ? "Escribe el motivo del escalamiento." : accion === "cierre" ? "Escribe la solución del ticket." : "Describe el seguimiento.",
      );
      return;
    }
    const ruta = accion === "seguimiento" ? "seguimientos" : accion;
    const cuerpo =
      accion === "seguimiento"
        ? { tipo, descripcion: texto.trim() }
        : accion === "escalamiento"
          ? { motivo: texto.trim() }
          : { solucion: texto.trim() };
    setEnviando(true);
    try {
      const actualizado = await llamarApi<VistaTicket>(`/tickets/${id}/${ruta}`, { method: "POST", body: JSON.stringify(cuerpo) });
      setTicket(actualizado);
      setTexto("");
      setExito(
        accion === "seguimiento"
          ? "Registramos el seguimiento."
          : accion === "escalamiento"
            ? `Escalamos el ticket al nivel ${actualizado.nivel}.`
            : "El ticket quedó cerrado.",
      );
    } catch (e) {
      setError(mensajeAccion(e, "No pudimos completar la acción. Inténtalo de nuevo."));
      if (e instanceof ErrorApi && e.estado === 409) void cargar();
    } finally {
      setEnviando(false);
    }
  }

  if (errorCarga) {
    return (
      <section className={gestion.tarjeta}>
        <div className={gestion.alertaError} role="alert">
          <Icono nombre="alerta" tamanio={20} />
          <span>{errorCarga}</span>
        </div>
        <Link href={esAgente ? "/tickets" : "/tickets/nuevo"} className={`${gestion.botonSecundario} ${styles.volver}`}>
          Volver
        </Link>
      </section>
    );
  }

  if (!ticket) {
    return (
      <section className={gestion.tarjeta}>
        <p className={gestion.vacio}>Cargando ticket…</p>
      </section>
    );
  }

  const puedeActuar = esAgente && ticket.estado !== "CERRADO";
  const textoBoton = accion === "seguimiento" ? "Registrar seguimiento" : accion === "escalamiento" ? "Escalar ticket" : "Cerrar ticket";
  const etiquetaTexto = accion === "seguimiento" ? "Descripción" : accion === "escalamiento" ? "Motivo del escalamiento" : "Solución";

  return (
    <div className={gestion.pagina}>
      <section className={gestion.tarjeta}>
        <header className={gestion.encabezado}>
          <h1>Ticket {ticket.consecutivo}</h1>
          <p>
            {ticket.categoria} · {ticket.sitioWeb}
          </p>
        </header>
        <div className={gestion.botones} style={{ justifyContent: "flex-start" }}>
          <InsigniaTono tono={TONO_ESTADO_TICKET[ticket.estado]} texto={ETIQUETA_ESTADO_TICKET[ticket.estado]} />
          <InsigniaTono tono={TONO_PRIORIDAD[ticket.prioridad]} texto={`Prioridad ${ETIQUETA_PRIORIDAD[ticket.prioridad].toLowerCase()}`} />
        </div>
        <dl className={gestion.datos}>
          <dt>Cliente</dt>
          <dd>{ticket.reportadoPor}</dd>
          <dt>Nivel</dt>
          <dd>{ticket.nivel ?? "Sin clasificar"}</dd>
          <dt>Agente</dt>
          <dd>{ticket.agenteAsignado ?? "En cola, sin agente"}</dd>
          <dt>Apertura</dt>
          <dd>{formatearFechaHora(ticket.fechaApertura)}</dd>
          <dt>Cierre</dt>
          <dd>{formatearFechaHora(ticket.fechaCierre)}</dd>
          <dt>Problema</dt>
          <dd className={styles.descripcion}>{ticket.descripcion}</dd>
          {ticket.solucion && (
            <>
              <dt>Solución</dt>
              <dd className={styles.descripcion}>{ticket.solucion}</dd>
            </>
          )}
        </dl>

        {puedeActuar && (
          <form className={gestion.formulario} onSubmit={enviar} noValidate>
            <h2 className={gestion.subtitulo}>Atender ticket</h2>
            <fieldset className={gestion.radios}>
              <legend className={gestion.oculto}>Acción</legend>
              {(["seguimiento", "escalamiento", "cierre"] as Accion[]).map((opcion) => (
                <label key={opcion}>
                  <input type="radio" name="accion" checked={accion === opcion} onChange={() => setAccion(opcion)} />
                  {opcion === "seguimiento" ? "Seguimiento" : opcion === "escalamiento" ? "Escalar" : "Cerrar"}
                </label>
              ))}
            </fieldset>
            {accion === "seguimiento" && (
              <label className={gestion.campo}>
                <span className={gestion.etiqueta}>Tipo</span>
                <select value={tipo} onChange={(e) => setTipo(e.target.value as "ACCION" | "COMUNICACION")}>
                  <option value="ACCION">{ETIQUETA_SEGUIMIENTO.ACCION}</option>
                  <option value="COMUNICACION">{ETIQUETA_SEGUIMIENTO.COMUNICACION}</option>
                </select>
              </label>
            )}
            <label className={`${gestion.campo} ${styles.campo}`}>
              <span className={gestion.etiqueta}>
                {etiquetaTexto} <span className={gestion.obligatorio}>*</span>
              </span>
              <textarea value={texto} maxLength={MAXIMO_TEXTO_TICKET} onChange={(e) => setTexto(e.target.value)} />
            </label>
            {error && (
              <div className={gestion.alertaError} role="alert">
                <Icono nombre="alerta" tamanio={20} />
                <span>{error}</span>
              </div>
            )}
            {exito && (
              <div className={gestion.alertaExito} role="status">
                <Icono nombre="informacion" tamanio={20} />
                <span>{exito}</span>
              </div>
            )}
            <div className={gestion.botones}>
              <button type="submit" className={gestion.botonPrimario} disabled={enviando}>
                <Icono nombre="enviar" tamanio={18} />
                {enviando ? "Enviando…" : textoBoton}
              </button>
            </div>
          </form>
        )}
      </section>

      <section className={gestion.tarjeta}>
        <header className={gestion.encabezado}>
          <h2>{ticket.estado === "CERRADO" ? "Bitácora del ticket cerrado" : "Seguimiento"}</h2>
          <p>
            {esContratante
              ? "Historial del ticket en orden cronológico: comunicaciones, escalamientos y cierre."
              : "Historial completo en orden cronológico: acciones, comunicaciones, escalamientos y cierre."}
          </p>
        </header>
        {ticket.seguimientos.length === 0 && <p className={gestion.vacio}>Todavía no hay seguimientos.</p>}
        <ol className={styles.lineaTiempo}>
          {ticket.seguimientos.map((s, indice) => (
            <li key={indice}>
              <div className={styles.cabeceraEvento}>
                <span>{ETIQUETA_SEGUIMIENTO[s.tipo]}</span>
                <span>{formatearFechaHora(s.fechaHora)}</span>
              </div>
              <span className={styles.descripcion}>{s.descripcion}</span>
            </li>
          ))}
        </ol>
        <Link href={esAgente ? "/tickets" : "/tickets/nuevo"} className={`${gestion.botonSecundario} ${styles.volver}`}>
          Volver
        </Link>
      </section>
    </div>
  );
}
