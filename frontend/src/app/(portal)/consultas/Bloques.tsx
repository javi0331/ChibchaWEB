"use client";

import { useState, type ReactNode } from "react";
import { Icono } from "@/components/Icono";
import { PAGINA_CONSULTA } from "@/lib/consultas";
import { consulta } from "@/lib/gestion";
import { useCarga } from "./useCarga";
import estilosGestion from "../gestion.module.css";
import estilos from "./consultas.module.css";

export function AlertaError({ texto }: { texto: string }) {
  return (
    <div className={estilosGestion.alertaError} role="alert">
      <Icono nombre="alerta" tamanio={20} />
      <span>{texto}</span>
    </div>
  );
}

interface PropiedadesCampo {
  id: string;
  etiqueta: string;
  valor: string;
  error: string | null;
  maximo?: number;
  alCambiar: (valor: string) => void;
}

export function CampoTexto({ id, etiqueta, valor, error, maximo, alCambiar }: PropiedadesCampo) {
  return (
    <div className={estilosGestion.campo}>
      <label htmlFor={id}>{etiqueta}</label>
      <input
        id={id}
        type="text"
        value={valor}
        maxLength={maximo}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onChange={(e) => alCambiar(e.target.value)}
      />
      {error && (
        <span id={`${id}-error`} className={estilos.errorCampo} role="alert">
          {error}
        </span>
      )}
    </div>
  );
}

interface PropiedadesAcciones {
  alLimpiar: () => void;
}

export function AccionesFiltro({ alLimpiar }: PropiedadesAcciones) {
  return (
    <div className={estilosGestion.botones}>
      <button type="submit" className={estilosGestion.botonPrimario}>
        <Icono nombre="buscar" tamanio={18} />
        Buscar
      </button>
      <button type="button" className={estilosGestion.botonSecundario} onClick={alLimpiar}>
        Limpiar
      </button>
    </div>
  );
}

export interface ColumnaConsulta<T> {
  titulo: string;
  celda: (fila: T) => ReactNode;
}

interface PropiedadesLista<T> {
  ruta: string;
  parametros: Record<string, string>;
  descripcion: string;
  columnas: ColumnaConsulta<T>[];
  clave: (fila: T) => number;
  nombre: (fila: T) => string;
  alSeleccionar: (fila: T) => void;
}

export function ListaConsulta<T>({ ruta, parametros, descripcion, columnas, clave, nombre, alSeleccionar }: PropiedadesLista<T>) {
  const [pagina, setPagina] = useState(1);
  const direccion = `${ruta}${consulta({ ...parametros, pagina })}`;
  const { datos, error, cargando } = useCarga<T[]>(direccion, "No pudimos cargar la consulta.");

  return (
    <div className={estilos.bloque}>
      {error && <AlertaError texto={error} />}
      {cargando && (
        <p className={estilosGestion.vacio} role="status">
          Cargando…
        </p>
      )}
      {!cargando && !error && datos?.length === 0 && (
        <p className={estilosGestion.vacio} role="status">
          No hay resultados con esos criterios.
        </p>
      )}
      {datos && datos.length > 0 && (
        <div className={estilosGestion.contenedorTabla}>
          <table className={estilosGestion.tabla}>
            <caption className={estilos.soloLectores}>{descripcion}</caption>
            <thead>
              <tr>
                {columnas.map((c) => (
                  <th key={c.titulo} scope="col">
                    {c.titulo}
                  </th>
                ))}
                <th scope="col">Detalle</th>
              </tr>
            </thead>
            <tbody>
              {datos.map((fila) => (
                <tr key={clave(fila)} onClick={() => alSeleccionar(fila)}>
                  {columnas.map((c) => (
                    <td key={c.titulo}>{c.celda(fila)}</td>
                  ))}
                  <td>
                    <button
                      type="button"
                      className={estilosGestion.botonSecundario}
                      aria-label={`Ver detalle de ${nombre(fila)}`}
                      onClick={(e) => {
                        e.stopPropagation();
                        alSeleccionar(fila);
                      }}
                    >
                      Ver
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <nav className={estilosGestion.paginacion} aria-label="Paginación">
        <button
          type="button"
          className={estilosGestion.botonSecundario}
          disabled={pagina === 1 || cargando}
          onClick={() => setPagina((p) => p - 1)}
        >
          Anterior
        </button>
        <span aria-live="polite">Página {pagina}</span>
        <button
          type="button"
          className={estilosGestion.botonSecundario}
          disabled={cargando || !datos || datos.length < PAGINA_CONSULTA}
          onClick={() => setPagina((p) => p + 1)}
        >
          Siguiente
        </button>
      </nav>
    </div>
  );
}

interface PropiedadesSeccion {
  titulo: string;
  children: ReactNode;
}

export function Seccion({ titulo, children }: PropiedadesSeccion) {
  return (
    <section className={estilos.seccion}>
      <h3>{titulo}</h3>
      {children}
    </section>
  );
}

interface PropiedadesSeccionCarga<T> {
  titulo: string;
  ruta: string;
  vacio: string;
  respaldo: string;
  children: (datos: T[]) => ReactNode;
}

export function SeccionCarga<T>({ titulo, ruta, vacio, respaldo, children }: PropiedadesSeccionCarga<T>) {
  const { datos, error, cargando } = useCarga<T[]>(ruta, respaldo);
  return (
    <Seccion titulo={titulo}>
      {cargando && (
        <p className={estilosGestion.vacio} role="status">
          Cargando…
        </p>
      )}
      {error && <AlertaError texto={error} />}
      {datos && datos.length === 0 && <p className={estilosGestion.vacio}>{vacio}</p>}
      {datos && datos.length > 0 && children(datos)}
    </Seccion>
  );
}

interface PropiedadesTablaSimple<T> {
  descripcion: string;
  columnas: ColumnaConsulta<T>[];
  filas: T[];
  clave: (fila: T) => string | number;
}

export function TablaSimple<T>({ descripcion, columnas, filas, clave }: PropiedadesTablaSimple<T>) {
  return (
    <div className={estilosGestion.contenedorTabla}>
      <table className={estilosGestion.tabla}>
        <caption className={estilos.soloLectores}>{descripcion}</caption>
        <thead>
          <tr>
            {columnas.map((c) => (
              <th key={c.titulo} scope="col">
                {c.titulo}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {filas.map((fila) => (
            <tr key={clave(fila)} className={estilos.filaEstatica}>
              {columnas.map((c) => (
                <td key={c.titulo}>{c.celda(fila)}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

export function Dato({ etiqueta, valor }: { etiqueta: string; valor: ReactNode }) {
  return (
    <>
      <dt>{etiqueta}</dt>
      <dd>{valor === null || valor === undefined || valor === "" ? "—" : valor}</dd>
    </>
  );
}
