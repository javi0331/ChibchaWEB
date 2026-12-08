"use client";

import { useState, type FormEvent } from "react";
import { BuscadorPersona } from "@/components/BuscadorPersona";
import { InsigniaTono } from "@/components/InsigniaTono";
import { buscarDistribuidores, type Candidato } from "@/lib/busqueda";
import {
  nombreCompleto,
  validarEntero,
  validarPais,
  validarTexto,
  type VistaClienteConsulta,
  type VistaDetalleClienteConsulta,
} from "@/lib/consultas";
import { formatearTelefono } from "@/lib/dominios";
import { formatearFechaIso } from "@/lib/dinero";
import { AccionesFiltro, AlertaError, CampoTexto, Dato, ListaConsulta, Seccion } from "./Bloques";
import { ListaSitios, SeccionPagos, SeccionTickets } from "./Secciones";
import { useCarga } from "./useCarga";
import gestion from "../gestion.module.css";
import estilos from "./consultas.module.css";

interface Filtros {
  documento: string;
  nombre: string;
  codigoPais: string;
  estado: string;
  idDistribuidor: string;
}

const SIN_FILTROS: Filtros = { documento: "", nombre: "", codigoPais: "", estado: "", idDistribuidor: "" };

type ErroresFiltros = Partial<Record<keyof Filtros, string>>;

function validar(filtros: Filtros, esPersonal: boolean): ErroresFiltros {
  const errores: ErroresFiltros = {};
  const documento = validarTexto(filtros.documento, 20, "El documento");
  const nombre = validarTexto(filtros.nombre, 80, "El nombre");
  const pais = validarPais(filtros.codigoPais);
  const distribuidor = esPersonal ? validarEntero(filtros.idDistribuidor, "El distribuidor") : null;
  if (documento) errores.documento = documento;
  if (nombre) errores.nombre = nombre;
  if (pais) errores.codigoPais = pais;
  if (distribuidor) errores.idDistribuidor = distribuidor;
  return errores;
}

interface PropiedadesPestana {
  esPersonal: boolean;
}

export function PestanaClientes({ esPersonal }: PropiedadesPestana) {
  const [borrador, setBorrador] = useState<Filtros>(SIN_FILTROS);
  const [aplicados, setAplicados] = useState<Filtros>(SIN_FILTROS);
  const [version, setVersion] = useState(0);
  const [errores, setErrores] = useState<ErroresFiltros>({});
  const [seleccionado, setSeleccionado] = useState<number | null>(null);
  const [distribuidor, setDistribuidor] = useState<Candidato | null>(null);

  function buscar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    const nuevos = validar(borrador, esPersonal);
    setErrores(nuevos);
    if (Object.keys(nuevos).length > 0) return;
    setAplicados(borrador);
    setVersion((v) => v + 1);
  }

  function limpiar() {
    setBorrador(SIN_FILTROS);
    setDistribuidor(null);
    setAplicados(SIN_FILTROS);
    setErrores({});
    setVersion((v) => v + 1);
  }

  if (seleccionado !== null) {
    return <DetalleCliente id={seleccionado} esPersonal={esPersonal} alVolver={() => setSeleccionado(null)} />;
  }

  return (
    <div className={estilos.bloque}>
      <form className={gestion.filtros} onSubmit={buscar} noValidate aria-label="Filtros de clientes">
        <CampoTexto id="cli-documento" etiqueta="Documento" valor={borrador.documento} maximo={20} error={errores.documento ?? null} alCambiar={(v) => setBorrador({ ...borrador, documento: v })} />
        <CampoTexto id="cli-nombre" etiqueta="Nombre" valor={borrador.nombre} maximo={80} error={errores.nombre ?? null} alCambiar={(v) => setBorrador({ ...borrador, nombre: v })} />
        <CampoTexto id="cli-pais" etiqueta="País (2 letras)" valor={borrador.codigoPais} maximo={2} error={errores.codigoPais ?? null} alCambiar={(v) => setBorrador({ ...borrador, codigoPais: v })} />
        <div className={gestion.campo}>
          <label htmlFor="cli-estado">Estado</label>
          <select id="cli-estado" value={borrador.estado} onChange={(e) => setBorrador({ ...borrador, estado: e.target.value })}>
            <option value="">Todos</option>
            <option value="ACTIVO">Activo</option>
            <option value="INACTIVO">Inactivo</option>
          </select>
        </div>
        {esPersonal && (
          <div className={gestion.campo}>
            <BuscadorPersona
              etiqueta="Distribuidor"
              buscar={buscarDistribuidores}
              elegido={distribuidor}
              alElegir={(d) => {
                setDistribuidor(d);
                setBorrador({ ...borrador, idDistribuidor: d ? String(d.id) : "" });
              }}
              ayuda="Busca por razón social o NIT."
            />
          </div>
        )}
        <AccionesFiltro alLimpiar={limpiar} />
      </form>
      <ListaConsulta<VistaClienteConsulta>
        key={version}
        ruta="/consultas/clientes"
        parametros={{ ...aplicados }}
        descripcion="Clientes"
        clave={(c) => c.id}
        nombre={(c) => nombreCompleto(c.nombres, c.apellidos)}
        alSeleccionar={(c) => setSeleccionado(c.id)}
        columnas={[
          { titulo: "Documento", celda: (c) => `${c.tipoDocumento} ${c.numeroDocumento}` },
          { titulo: "Nombre", celda: (c) => nombreCompleto(c.nombres, c.apellidos) },
          { titulo: "Correo", celda: (c) => c.correo },
          { titulo: "Ubicación", celda: (c) => `${c.ciudad}, ${c.codigoPais}` },
          { titulo: "Estado", celda: (c) => <InsigniaTono tono={c.estado === "ACTIVO" ? "exito" : "neutro"} texto={c.estado === "ACTIVO" ? "Activo" : "Inactivo"} /> },
        ]}
      />
    </div>
  );
}

interface PropiedadesDetalle {
  id: number;
  esPersonal: boolean;
  alVolver: () => void;
}

export function DetalleCliente({ id, esPersonal, alVolver }: PropiedadesDetalle) {
  const { datos, error, cargando } = useCarga<VistaDetalleClienteConsulta>(`/consultas/clientes/${id}`, "No pudimos cargar el cliente.");

  return (
    <div className={estilos.detalle}>
      <div className={estilos.cabeceraDetalle}>
        <button type="button" className={gestion.botonSecundario} onClick={alVolver}>
          Volver a la lista
        </button>
      </div>
      {cargando && <p className={gestion.vacio} role="status">Cargando cliente…</p>}
      {error && <AlertaError texto={error} />}
      {datos && (
        <>
          <h2>{nombreCompleto(datos.perfil.nombres, datos.perfil.apellidos)}</h2>
          <Seccion titulo="Datos del cliente">
            <dl className={gestion.datos}>
              <Dato etiqueta="Documento" valor={`${datos.perfil.tipoDocumento} ${datos.perfil.numeroDocumento}`} />
              <Dato etiqueta="Correo" valor={datos.perfil.correo} />
              <Dato etiqueta="Teléfono" valor={formatearTelefono(datos.perfil.telefono)} />
              <Dato etiqueta="Estado" valor={datos.perfil.estado === "ACTIVO" ? "Activo" : "Inactivo"} />
              <Dato etiqueta="Registro" valor={formatearFechaIso(datos.fechaRegistro)} />
              <Dato etiqueta="Distribuidor" valor={datos.idDistribuidor} />
              <Dato etiqueta="Dirección" valor={datos.perfil.direccion.lineaDireccion} />
              <Dato etiqueta="Ciudad" valor={[datos.perfil.direccion.ciudad, datos.perfil.direccion.region].filter(Boolean).join(", ")} />
              <Dato etiqueta="País" valor={datos.perfil.direccion.codigoPais} />
              <Dato etiqueta="Código postal" valor={datos.perfil.direccion.codigoPostal} />
            </dl>
          </Seccion>
          {esPersonal && (
            <Seccion titulo="Tarjetas">
              {datos.perfil.tarjetas.length === 0 ? (
                <p>No tiene tarjetas registradas.</p>
              ) : (
                <ul className={estilos.listaSimple}>
                  {datos.perfil.tarjetas.map((t) => (
                    <li key={t.id}>
                      {t.franquicia} <span className={estilos.tarjeta}>{t.numero}</span> · {t.nombreTitular} · vence{" "}
                      {String(t.mesVencimiento).padStart(2, "0")}/{t.anioVencimiento}
                    </li>
                  ))}
                </ul>
              )}
            </Seccion>
          )}
          <Seccion titulo="Sitios web y dominios">
            <ListaSitios sitios={datos.sitiosWeb} />
          </Seccion>
          {esPersonal && <SeccionPagos ruta={`/consultas/clientes/${id}/pagos`} />}
          {esPersonal && <SeccionTickets titulo="Tickets" ruta={`/consultas/clientes/${id}/tickets`} />}
        </>
      )}
    </div>
  );
}
