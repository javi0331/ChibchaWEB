"use client";

import { InsigniaTono } from "@/components/InsigniaTono";
import type { VistaLiquidacionConsulta, VistaPagoConsulta, VistaSitioDetallado } from "@/lib/consultas";
import { formatearFechaHora } from "@/lib/dominios";
import { formatearDinero, formatearFechaIso, formatearPorcentaje } from "@/lib/dinero";
import {
  ETIQUETA_ESTADO_TICKET,
  ETIQUETA_PRIORIDAD,
  TONO_ESTADO_TICKET,
  TONO_PRIORIDAD,
  type VistaTicketResumen,
} from "@/lib/tickets";
import { SeccionCarga, TablaSimple } from "./Bloques";
import estilos from "./consultas.module.css";

export function SeccionPagos({ ruta }: { ruta: string }) {
  return (
    <SeccionCarga<VistaPagoConsulta>
      titulo="Pagos"
      ruta={ruta}
      vacio="No hay pagos registrados."
      respaldo="No pudimos cargar los pagos."
    >
      {(pagos) => (
        <TablaSimple
          descripcion="Pagos registrados"
          filas={pagos}
          clave={(p) => p.referencia}
          columnas={[
            { titulo: "Referencia", celda: (p) => p.referencia },
            { titulo: "Fecha", celda: (p) => formatearFechaHora(p.fechaHora) },
            { titulo: "Medio de pago", celda: (p) => p.medioPago },
            { titulo: "Monto", celda: (p) => formatearDinero(p.monto, p.moneda) },
            { titulo: "Estado", celda: (p) => p.estado },
          ]}
        />
      )}
    </SeccionCarga>
  );
}

export function SeccionTickets({ ruta, titulo }: { ruta: string; titulo: string }) {
  return (
    <SeccionCarga<VistaTicketResumen>
      titulo={titulo}
      ruta={ruta}
      vacio="No hay tickets."
      respaldo="No pudimos cargar los tickets."
    >
      {(tickets) => (
        <TablaSimple
          descripcion={titulo}
          filas={tickets}
          clave={(t) => t.id}
          columnas={[
            { titulo: "Consecutivo", celda: (t) => t.consecutivo },
            { titulo: "Problema", celda: (t) => t.categoria },
            { titulo: "Sitio", celda: (t) => t.sitioWeb },
            { titulo: "Estado", celda: (t) => <InsigniaTono tono={TONO_ESTADO_TICKET[t.estado]} texto={ETIQUETA_ESTADO_TICKET[t.estado]} /> },
            { titulo: "Prioridad", celda: (t) => <InsigniaTono tono={TONO_PRIORIDAD[t.prioridad]} texto={ETIQUETA_PRIORIDAD[t.prioridad]} /> },
            { titulo: "Apertura", celda: (t) => formatearFechaHora(t.fechaApertura) },
          ]}
        />
      )}
    </SeccionCarga>
  );
}

export function SeccionLiquidaciones({ ruta }: { ruta: string }) {
  return (
    <SeccionCarga<VistaLiquidacionConsulta>
      titulo="Liquidaciones de comisión"
      ruta={ruta}
      vacio="No hay liquidaciones."
      respaldo="No pudimos cargar las liquidaciones."
    >
      {(liquidaciones) => (
        <TablaSimple
          descripcion="Liquidaciones de comisión"
          filas={liquidaciones}
          clave={(l) => l.id}
          columnas={[
            { titulo: "Número", celda: (l) => l.numero },
            { titulo: "Periodo", celda: (l) => `${formatearFechaIso(l.periodoInicio)} a ${formatearFechaIso(l.periodoFin)}` },
            { titulo: "Dominios", celda: (l) => l.numeroDominios },
            { titulo: "Tasa", celda: (l) => formatearPorcentaje(l.tasaAplicada) },
            { titulo: "Comisión", celda: (l) => formatearDinero(l.valorComision, l.moneda) },
            { titulo: "Estado", celda: (l) => l.estado },
          ]}
        />
      )}
    </SeccionCarga>
  );
}

export function ListaSitios({ sitios }: { sitios: VistaSitioDetallado[] }) {
  if (sitios.length === 0) return <p>No tiene sitios web.</p>;
  return (
    <ul className={estilos.listaSimple}>
      {sitios.map(({ sitio, dominios }) => (
        <li key={sitio.id} className={estilos.sitio}>
          <strong>{sitio.nombre}</strong>
          <span>
            {sitio.plataforma} · {sitio.paquete} · plan {sitio.plan} · {sitio.estado}
          </span>
          <span>
            Próximo cobro {formatearFechaIso(sitio.fechaProximoCobro)} · {formatearDinero(sitio.valorPeriodo.monto, sitio.valorPeriodo.moneda)}
          </span>
          {dominios.length === 0 ? (
            <span>Sin dominios.</span>
          ) : (
            <TablaSimple
              descripcion={`Dominios de ${sitio.nombre}`}
              filas={dominios}
              clave={(d) => d.id}
              columnas={[
                { titulo: "Dominio", celda: (d) => d.nombre },
                { titulo: "Estado", celda: (d) => d.estado },
                { titulo: "Registro", celda: (d) => formatearFechaIso(d.fechaRegistro) },
                { titulo: "Vencimiento", celda: (d) => formatearFechaIso(d.fechaVencimiento) },
              ]}
            />
          )}
        </li>
      ))}
    </ul>
  );
}
