"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useSesion } from "@/components/ContextoSesion";
import { EnConstruccion } from "@/components/EnConstruccion";
import { Icono } from "@/components/Icono";
import { llamarApi } from "@/lib/api";
import type { VistaSitioWeb } from "@/lib/dominios";
import { mensajeDeError } from "@/lib/gestion";
import { tieneAlgunRol } from "@/lib/sesion";
import { MAXIMO_TEXTO_TICKET, type VistaCategoria, type VistaTicket, type VistaTicketResumen } from "@/lib/tickets";
import { TablaTickets } from "../TablaTickets";
import gestion from "../../gestion.module.css";
import styles from "../tickets.module.css";

const MINIMO_DESCRIPCION = 10;

interface SitioDeCartera {
  id: number;
  nombre: string;
  cliente: string;
}

export default function PaginaRadicarTicket() {
  const sesion = useSesion();
  const esDistribuidor = tieneAlgunRol(sesion, "DISTRIBUIDOR");
  const esCliente = esDistribuidor || tieneAlgunRol(sesion, "CLIENTE", "CONTRATANTE");
  const [sitios, setSitios] = useState<Pick<VistaSitioWeb, "id" | "nombre">[]>([]);
  const [clientesPorSitio, setClientesPorSitio] = useState<Record<number, string>>({});
  const [categorias, setCategorias] = useState<VistaCategoria[]>([]);
  const [tickets, setTickets] = useState<VistaTicketResumen[] | null>(null);
  const [errorLista, setErrorLista] = useState<string | null>(null);
  const [idSitio, setIdSitio] = useState("");
  const [idCategoria, setIdCategoria] = useState("");
  const [descripcion, setDescripcion] = useState("");
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);

  const cargarTickets = useCallback(() => {
    llamarApi<VistaTicketResumen[]>("/tickets")
      .then((lista) => {
        setTickets(lista);
        setErrorLista(null);
      })
      .catch((e) => {
        setTickets([]);
        setErrorLista(mensajeDeError(e, "No pudimos cargar tus tickets."));
      });
  }, []);

  useEffect(() => {
    if (!esCliente) return;
    if (esDistribuidor) {
      llamarApi<SitioDeCartera[]>("/tickets/sitios-cartera")
        .then((lista) => {
          setSitios(lista);
          setClientesPorSitio(Object.fromEntries(lista.map((s) => [s.id, s.cliente])));
        })
        .catch(() => setSitios([]));
    } else {
      llamarApi<VistaSitioWeb[]>("/sitios-web/mios").then(setSitios).catch(() => setSitios([]));
    }
    llamarApi<VistaCategoria[]>("/tickets/categorias")
      .then(setCategorias)
      .catch((e) => setError(mensajeDeError(e, "No pudimos cargar las categorías de problema.")));
    cargarTickets();
  }, [esCliente, esDistribuidor, cargarTickets]);

  if (!esCliente) {
    return <EnConstruccion titulo="Nuevo ticket de soporte" detalle="" rolRequerido="CLIENTE" />;
  }

  const sitioElegido = idSitio || String(sitios[0]?.id ?? "");
  const categoriaElegida = idCategoria || String(categorias[0]?.id ?? "");
  const categoria = categorias.find((c) => String(c.id) === categoriaElegida);

  async function radicar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setError(null);
    setExito(null);
    if (!sitioElegido) {
      setError(
        esDistribuidor
          ? "Tu cartera no tiene sitios web activos para radicar un ticket."
          : "Necesitas un sitio web registrado para radicar un ticket.",
      );
      return;
    }
    if (!categoriaElegida) {
      setError("Elige la categoría del problema.");
      return;
    }
    if (descripcion.trim().length < MINIMO_DESCRIPCION) {
      setError(`Describe el problema con al menos ${MINIMO_DESCRIPCION} caracteres.`);
      return;
    }
    setEnviando(true);
    try {
      const ticket = await llamarApi<VistaTicket>("/tickets", {
        method: "POST",
        body: JSON.stringify({
          idSitioWeb: Number(sitioElegido),
          idCategoria: Number(categoriaElegida),
          descripcion: descripcion.trim(),
        }),
      });
      setExito(
        ticket.agenteAsignado
          ? `Radicamos el ticket ${ticket.consecutivo}. Quedó en el nivel ${ticket.nivel} y lo atiende ${ticket.agenteAsignado}.`
          : `Radicamos el ticket ${ticket.consecutivo}. Quedó en cola en el nivel ${ticket.nivel ?? "inicial"} hasta que haya un agente disponible.`,
      );
      setDescripcion("");
      cargarTickets();
    } catch (e) {
      setError(mensajeDeError(e, "No pudimos radicar el ticket. Inténtalo de nuevo."));
    } finally {
      setEnviando(false);
    }
  }

  return (
    <div className={gestion.pagina}>
      <section className={gestion.tarjeta}>
        <header className={gestion.encabezado}>
          <h1>
            <Icono nombre="soporte" tamanio={22} />
            Nuevo ticket de soporte
          </h1>
          <p>
            {esDistribuidor
              ? "Elige un sitio web de un cliente de tu cartera y cuéntanos el problema. Lo clasificamos y lo asignamos a un agente automáticamente."
              : "Cuéntanos el problema de tu sitio web. Lo clasificamos y lo asignamos a un agente automáticamente."}
          </p>
        </header>

        <form className={gestion.formulario} onSubmit={radicar} noValidate>
          <label className={gestion.campo}>
            <span className={gestion.etiqueta}>
              Sitio web afectado <span className={gestion.obligatorio}>*</span>
            </span>
            <select value={sitioElegido} onChange={(e) => setIdSitio(e.target.value)}>
              {sitios.length === 0 && (
                <option value="">{esDistribuidor ? "Tu cartera no tiene sitios activos" : "No tienes sitios registrados"}</option>
              )}
              {sitios.map((s) => (
                <option key={s.id} value={s.id}>
                  {esDistribuidor && clientesPorSitio[s.id] ? s.nombre + " (" + clientesPorSitio[s.id] + ")" : s.nombre}
                </option>
              ))}
            </select>
          </label>
          <label className={gestion.campo}>
            <span className={gestion.etiqueta}>
              Categoría del problema <span className={gestion.obligatorio}>*</span>
            </span>
            <select value={categoriaElegida} onChange={(e) => setIdCategoria(e.target.value)}>
              {categorias.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.nombre}
                </option>
              ))}
            </select>
            {categoria && <span className={gestion.ayuda}>{categoria.descripcion}</span>}
          </label>
          <label className={`${gestion.campo} ${styles.campo}`}>
            <span className={gestion.etiqueta}>
              Descripción <span className={gestion.obligatorio}>*</span>
            </span>
            <textarea
              value={descripcion}
              maxLength={MAXIMO_TEXTO_TICKET}
              onChange={(e) => setDescripcion(e.target.value)}
            />
            <span className={gestion.ayuda}>
              {descripcion.length} de {MAXIMO_TEXTO_TICKET} caracteres
            </span>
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
              {enviando ? "Radicando…" : "Radicar ticket"}
            </button>
          </div>
        </form>
      </section>

      <section className={gestion.tarjeta}>
        <header className={gestion.encabezado}>
          <h2>Mis tickets</h2>
          <p>Selecciona un ticket para ver su estado y seguimiento.</p>
        </header>
        {errorLista && (
          <div className={gestion.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={20} />
            <span>{errorLista}</span>
          </div>
        )}
        {!errorLista && tickets === null && <p className={gestion.vacio}>Cargando tickets…</p>}
        {tickets?.length === 0 && !errorLista && <p className={gestion.vacio}>Todavía no has radicado tickets.</p>}
        {tickets && tickets.length > 0 && <TablaTickets tickets={tickets} mostrarCliente={false} />}
      </section>
    </div>
  );
}
