"use client";

import { useState, type KeyboardEvent } from "react";
import { ErrorApi } from "@/lib/api";
import type { Candidato } from "@/lib/busqueda";
import styles from "./BuscadorPersona.module.css";

interface PropiedadesBuscador {
  etiqueta: string;
  buscar: (texto: string) => Promise<Candidato[]>;
  elegido: Candidato | null;
  alElegir: (candidato: Candidato | null) => void;
  ayuda?: string;
  sinResultados?: string;
}

export function BuscadorPersona({ etiqueta, buscar, elegido, alElegir, ayuda, sinResultados }: PropiedadesBuscador) {
  const [texto, setTexto] = useState("");
  const [resultados, setResultados] = useState<Candidato[] | null>(null);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function ejecutar() {
    if (!texto.trim()) {
      setError("Escribe un nombre, documento o correo.");
      return;
    }
    setError(null);
    setCargando(true);
    try {
      setResultados(await buscar(texto));
    } catch (e) {
      setResultados(null);
      setError(e instanceof ErrorApi ? e.message : "No pudimos buscar. Inténtalo de nuevo.");
    } finally {
      setCargando(false);
    }
  }

  function alTeclear(evento: KeyboardEvent<HTMLInputElement>) {
    if (evento.key === "Enter") {
      evento.preventDefault();
      void ejecutar();
    }
  }

  if (elegido) {
    return (
      <div className={styles.contenedor}>
        <span className={styles.etiqueta}>{etiqueta}</span>
        <div className={styles.elegido}>
          <span>
            {elegido.nombre} · {elegido.documento} · {elegido.correo}
          </span>
          <button type="button" className={styles.boton} onClick={() => alElegir(null)}>
            Cambiar
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className={styles.contenedor}>
      <span className={styles.etiqueta}>{etiqueta}</span>
      <div className={styles.barra}>
        <input
          type="text"
          value={texto}
          onChange={(e) => setTexto(e.target.value)}
          onKeyDown={alTeclear}
          maxLength={254}
          autoComplete="off"
          placeholder="Nombre, documento o correo"
          aria-label={etiqueta}
        />
        <button type="button" className={styles.boton} onClick={() => void ejecutar()} disabled={cargando}>
          {cargando ? "Buscando…" : "Buscar"}
        </button>
      </div>
      {ayuda && <span className={styles.ayuda}>{ayuda}</span>}
      {error && (
        <span className={styles.error} role="alert">
          {error}
        </span>
      )}
      {resultados && resultados.length === 0 && (
        <span className={styles.ayuda}>{sinResultados ?? "No encontramos coincidencias."}</span>
      )}
      {resultados && resultados.length > 0 && (
        <ul className={styles.lista}>
          {resultados.map((c) => (
            <li key={`${c.tipo ?? "C"}-${c.id}`}>
              <button
                type="button"
                className={styles.opcion}
                onClick={() => {
                  alElegir(c);
                  setResultados(null);
                  setTexto("");
                }}
              >
                <span>
                  {c.nombre}
                  {c.tipo === "DISTRIBUIDOR" ? " (distribuidor)" : ""}
                </span>
                <small>
                  {c.documento} · {c.correo}
                </small>
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
