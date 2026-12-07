"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useSesion } from "@/components/ContextoSesion";
import { EnConstruccion } from "@/components/EnConstruccion";
import { Icono } from "@/components/Icono";
import { llamarApi } from "@/lib/api";
import { TAMANIO_PAGINA, consulta, mensajeDeError } from "@/lib/gestion";
import { tieneAlgunRol } from "@/lib/sesion";
import { ESTADOS_TICKET, ETIQUETA_ESTADO_TICKET, NIVELES_SOPORTE, type VistaTicketResumen } from "@/lib/tickets";
import { TablaTickets } from "./TablaTickets";
import styles from "../gestion.module.css";

interface Filtros {
  consecutivo: string;
  estado: string;
  nivel: string;
  desde: string;
  hasta: string;
}

const SIN_FILTROS: Filtros = { consecutivo: "", estado: "", nivel: "", desde: "", hasta: "" };

export default function PaginaBandejaTickets() {
  const sesion = useSesion();
  const autorizado = tieneAlgunRol(sesion, "AGENTE_SOPORTE", "EMPLEADO");
  const esAgente = tieneAlgunRol(sesion, "AGENTE_SOPORTE");
  const [filtros, setFiltros] = useState<Filtros>(SIN_FILTROS);
  const [aplicados, setAplicados] = useState<Filtros>(SIN_FILTROS);
  const [pagina, setPagina] = useState(1);
  const [tickets, setTickets] = useState<VistaTicketResumen[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(() => {
    llamarApi<VistaTicketResumen[]>(`/tickets${consulta({ ...aplicados, pagina, tamanio: TAMANIO_PAGINA })}`)
      .then((lista) => {
        setTickets(lista);
        setError(null);
      })
      .catch((e) => {
        setTickets([]);
        setError(mensajeDeError(e, "No pudimos cargar los tickets."));
      });
  }, [aplicados, pagina]);

  useEffect(() => {
    if (autorizado) cargar();
  }, [autorizado, cargar]);

  function buscar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setPagina(1);
    setAplicados(filtros);
  }

  function limpiar() {
    setFiltros(SIN_FILTROS);
    setAplicados(SIN_FILTROS);
    setPagina(1);
  }

  if (!autorizado) {
    return <EnConstruccion titulo="Bandeja de tickets" detalle="" rolRequerido="AGENTE_SOPORTE" />;
  }

  return (
    <section className={styles.tarjeta}>
      <header className={styles.encabezado}>
        <h1>Bandeja de tickets</h1>
        <p>
          {esAgente
            ? "Estos son los tickets asignados a ti. Abre uno para registrar seguimiento, escalarlo o cerrarlo."
            : "Consulta los tickets de soporte y su estado."}
        </p>
      </header>

      <form className={styles.filtros} onSubmit={buscar}>
        <input
          type="text"
          aria-label="Consecutivo"
          placeholder="Consecutivo"
          value={filtros.consecutivo}
          maxLength={30}
          onChange={(e) => setFiltros({ ...filtros, consecutivo: e.target.value })}
        />
        <select
          aria-label="Estado"
          value={filtros.estado}
          onChange={(e) => setFiltros({ ...filtros, estado: e.target.value })}
        >
          <option value="">Todos los estados</option>
          {ESTADOS_TICKET.map((estado) => (
            <option key={estado} value={estado}>
              {ETIQUETA_ESTADO_TICKET[estado]}
            </option>
          ))}
        </select>
        <select aria-label="Nivel" value={filtros.nivel} onChange={(e) => setFiltros({ ...filtros, nivel: e.target.value })}>
          <option value="">Todos los niveles</option>
          {NIVELES_SOPORTE.map((nivel) => (
            <option key={nivel.id} value={nivel.codigo}>
              {nivel.codigo} · {nivel.nombre}
            </option>
          ))}
        </select>
        <input type="date" aria-label="Desde" value={filtros.desde} onChange={(e) => setFiltros({ ...filtros, desde: e.target.value })} />
        <input type="date" aria-label="Hasta" value={filtros.hasta} onChange={(e) => setFiltros({ ...filtros, hasta: e.target.value })} />
        <button type="submit" className={styles.botonPrimario}>
          <Icono nombre="buscar" tamanio={18} />
          Buscar
        </button>
        <button type="button" className={styles.botonSecundario} onClick={limpiar}>
          Limpiar
        </button>
      </form>

      {error && (
        <div className={styles.alertaError} role="alert">
          <Icono nombre="alerta" tamanio={20} />
          <span>{error}</span>
        </div>
      )}
      {!error && tickets === null && <p className={styles.vacio}>Cargando tickets…</p>}
      {!error && tickets?.length === 0 && <p className={styles.vacio}>No hay tickets con esos criterios.</p>}
      {tickets && tickets.length > 0 && <TablaTickets tickets={tickets} mostrarCliente />}

      <div className={styles.paginacion}>
        <button type="button" className={styles.botonSecundario} disabled={pagina === 1} onClick={() => setPagina((p) => p - 1)}>
          Anterior
        </button>
        <span>Página {pagina}</span>
        <button
          type="button"
          className={styles.botonSecundario}
          disabled={!tickets || tickets.length < TAMANIO_PAGINA}
          onClick={() => setPagina((p) => p + 1)}
        >
          Siguiente
        </button>
      </div>
    </section>
  );
}
