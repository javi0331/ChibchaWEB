"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Icono } from "@/components/Icono";
import { llamarApi } from "@/lib/api";
import {
  ETIQUETA_CATEGORIA,
  PAISES,
  TAMANIO_PAGINA,
  consulta,
  mensajeDeError,
  type VistaDistribuidor,
} from "@/lib/gestion";
import { DetalleDistribuidor } from "./DetalleDistribuidor";
import styles from "../gestion.module.css";

interface Filtros {
  razonSocial: string;
  nit: string;
  codigoPais: string;
  categoria: string;
}

const SIN_FILTROS: Filtros = { razonSocial: "", nit: "", codigoPais: "", categoria: "" };

interface PropiedadesLista {
  version: number;
  idSeleccionado: number | null;
  alSeleccionar: (id: number) => void;
}

export function ListaDistribuidores({ version, idSeleccionado, alSeleccionar }: PropiedadesLista) {
  const [filtros, setFiltros] = useState<Filtros>(SIN_FILTROS);
  const [aplicados, setAplicados] = useState<Filtros>(SIN_FILTROS);
  const [pagina, setPagina] = useState(1);
  const [lista, setLista] = useState<VistaDistribuidor[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [recarga, setRecarga] = useState(0);

  const cargar = useCallback(() => {
    llamarApi<VistaDistribuidor[]>(`/distribuidores${consulta({ ...aplicados, pagina, tamanio: TAMANIO_PAGINA })}`)
      .then((datos) => {
        setLista(datos);
        setError(null);
      })
      .catch((e) => {
        setLista([]);
        setError(mensajeDeError(e, "No pudimos cargar los distribuidores."));
      });
  }, [aplicados, pagina]);

  useEffect(() => {
    cargar();
  }, [cargar, version, recarga]);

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

  return (
    <section className={styles.tarjeta}>
      <header className={styles.encabezado}>
        <h2>Distribuidores</h2>
        <p>Consulta los distribuidores, su categoría y asocia clientes a su cartera.</p>
      </header>

      <form className={styles.filtros} onSubmit={buscar}>
        <input
          type="text"
          aria-label="Razón social"
          placeholder="Razón social"
          value={filtros.razonSocial}
          maxLength={120}
          onChange={(e) => setFiltros({ ...filtros, razonSocial: e.target.value })}
        />
        <input
          type="text"
          aria-label="NIT"
          placeholder="NIT"
          value={filtros.nit}
          maxLength={20}
          onChange={(e) => setFiltros({ ...filtros, nit: e.target.value })}
        />
        <select
          aria-label="País"
          value={filtros.codigoPais}
          onChange={(e) => setFiltros({ ...filtros, codigoPais: e.target.value })}
        >
          <option value="">Todos los países</option>
          {PAISES.map((p) => (
            <option key={p.valor} value={p.valor}>
              {p.etiqueta}
            </option>
          ))}
        </select>
        <select
          aria-label="Categoría"
          value={filtros.categoria}
          onChange={(e) => setFiltros({ ...filtros, categoria: e.target.value })}
        >
          <option value="">Todas las categorías</option>
          <option value="BASICO">Básico</option>
          <option value="PREMIUM">Premium</option>
        </select>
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
      {!error && lista === null && <p className={styles.vacio}>Cargando distribuidores…</p>}
      {!error && lista?.length === 0 && <p className={styles.vacio}>No hay distribuidores con esos criterios.</p>}

      {lista && lista.length > 0 && (
        <div className={styles.contenedorTabla}>
          <table className={styles.tabla}>
            <thead>
              <tr>
                <th>Razón social</th>
                <th>NIT</th>
                <th>Ubicación</th>
                <th>Categoría</th>
              </tr>
            </thead>
            <tbody>
              {lista.map((d) => (
                <tr
                  key={d.id}
                  className={d.id === idSeleccionado ? styles.filaSeleccionada : undefined}
                  onClick={() => alSeleccionar(d.id)}
                >
                  <td>
                    {d.razonSocial}
                    <span className={styles.secundario}>{d.correo}</span>
                  </td>
                  <td className={styles.sinCorte}>{d.nit}</td>
                  <td>
                    {d.ciudad} ({d.codigoPais})
                  </td>
                  <td>
                    <span className={`${styles.insignia} ${d.categoria === "PREMIUM" ? styles.insigniaAzul : ""}`}>
                      {ETIQUETA_CATEGORIA[d.categoria]}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className={styles.paginacion}>
        <button
          type="button"
          className={styles.botonSecundario}
          disabled={pagina === 1}
          onClick={() => setPagina((p) => p - 1)}
        >
          Anterior
        </button>
        <span>Página {pagina}</span>
        <button
          type="button"
          className={styles.botonSecundario}
          disabled={!lista || lista.length < TAMANIO_PAGINA}
          onClick={() => setPagina((p) => p + 1)}
        >
          Siguiente
        </button>
      </div>

      {idSeleccionado !== null && (
        <DetalleDistribuidor key={idSeleccionado} id={idSeleccionado} alCambiar={() => setRecarga((r) => r + 1)} />
      )}
    </section>
  );
}
