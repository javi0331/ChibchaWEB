"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { Icono } from "@/components/Icono";
import { llamarApi } from "@/lib/api";
import { formatearTelefono } from "@/lib/dominios";
import { TAMANIO_PAGINA, consulta, mensajeDeError, type VistaEmpleado } from "@/lib/gestion";
import styles from "../gestion.module.css";

interface Filtros {
  documento: string;
  nombre: string;
  cargo: string;
  estado: string;
}

const SIN_FILTROS: Filtros = { documento: "", nombre: "", cargo: "", estado: "" };

export function ListaEmpleados({ version }: { version: number }) {
  const [filtros, setFiltros] = useState<Filtros>(SIN_FILTROS);
  const [aplicados, setAplicados] = useState<Filtros>(SIN_FILTROS);
  const [pagina, setPagina] = useState(1);
  const [empleados, setEmpleados] = useState<VistaEmpleado[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [idSeleccionado, setIdSeleccionado] = useState<number | null>(null);

  const cargar = useCallback(() => {
    llamarApi<VistaEmpleado[]>(`/empleados${consulta({ ...aplicados, pagina, tamanio: TAMANIO_PAGINA })}`)
      .then((lista) => {
        setEmpleados(lista);
        setError(null);
      })
      .catch((e) => {
        setEmpleados([]);
        setError(mensajeDeError(e, "No pudimos cargar los empleados."));
      });
  }, [aplicados, pagina]);

  useEffect(() => {
    cargar();
  }, [cargar, version]);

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

  const seleccionado = empleados?.find((e) => e.id === idSeleccionado) ?? null;

  return (
    <section className={styles.tarjeta}>
      <header className={styles.encabezado}>
        <h2>Empleados</h2>
        <p>Consulta al personal registrado y filtra por documento, nombre, cargo o estado.</p>
      </header>

      <form className={styles.filtros} onSubmit={buscar}>
        <input
          type="text"
          aria-label="Documento"
          placeholder="Documento"
          value={filtros.documento}
          maxLength={20}
          onChange={(e) => setFiltros({ ...filtros, documento: e.target.value })}
        />
        <input
          type="text"
          aria-label="Nombre"
          placeholder="Nombre"
          value={filtros.nombre}
          maxLength={80}
          onChange={(e) => setFiltros({ ...filtros, nombre: e.target.value })}
        />
        <input
          type="text"
          aria-label="Cargo"
          placeholder="Cargo"
          value={filtros.cargo}
          maxLength={60}
          onChange={(e) => setFiltros({ ...filtros, cargo: e.target.value })}
        />
        <select
          aria-label="Estado"
          value={filtros.estado}
          onChange={(e) => setFiltros({ ...filtros, estado: e.target.value })}
        >
          <option value="">Todos los estados</option>
          <option value="ACTIVO">Activo</option>
          <option value="INACTIVO">Inactivo</option>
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
      {!error && empleados === null && <p className={styles.vacio}>Cargando empleados…</p>}
      {!error && empleados?.length === 0 && <p className={styles.vacio}>No hay empleados con esos criterios.</p>}

      {empleados && empleados.length > 0 && (
        <div className={styles.contenedorTabla}>
          <table className={styles.tabla}>
            <thead>
              <tr>
                <th>Nombre</th>
                <th>Cargo</th>
                <th>Área</th>
                <th>Ingreso</th>
                <th>Estado</th>
              </tr>
            </thead>
            <tbody>
              {empleados.map((e) => (
                <tr
                  key={e.id}
                  className={e.id === seleccionado?.id ? styles.filaSeleccionada : undefined}
                  onClick={() => setIdSeleccionado(e.id)}
                >
                  <td>
                    {e.nombres} {e.apellidos}
                    <span className={styles.secundario}>{e.correo}</span>
                  </td>
                  <td>
                    {e.cargo}
                    {e.especialidad && <span className={styles.secundario}>Especialidad: {e.especialidad}</span>}
                  </td>
                  <td>{e.area}</td>
                  <td className={styles.sinCorte}>{e.fechaIngreso}</td>
                  <td>
                    <span className={`${styles.insignia} ${e.estado === "ACTIVO" ? styles.insigniaVerde : ""}`}>
                      {e.estado === "ACTIVO" ? "Activo" : "Inactivo"}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {seleccionado && (
        <dl className={styles.datos}>
          <dt>Documento</dt>
          <dd>{seleccionado.tipoDocumento}</dd>
          <dt>Teléfono</dt>
          <dd>{formatearTelefono(seleccionado.telefono)}</dd>
          {seleccionado.habilitado !== null && (
            <>
              <dt>Habilitado para tickets</dt>
              <dd>{seleccionado.habilitado ? "Sí" : "No"}</dd>
            </>
          )}
        </dl>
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
          disabled={!empleados || empleados.length < TAMANIO_PAGINA}
          onClick={() => setPagina((p) => p + 1)}
        >
          Siguiente
        </button>
      </div>
    </section>
  );
}
