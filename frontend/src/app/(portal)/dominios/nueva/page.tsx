"use client";

import { useCallback, useEffect, useState } from "react";
import { useSesion } from "@/components/ContextoSesion";
import { EnConstruccion } from "@/components/EnConstruccion";
import { ErrorApi, llamarApi } from "@/lib/api";
import type { VistaSolicitud } from "@/lib/dominios";
import { FormularioSolicitud } from "./FormularioSolicitud";
import { PanelSolicitudes } from "./PanelSolicitudes";
import styles from "./nueva.module.css";

export default function PaginaNuevaSolicitud() {
  const sesion = useSesion();
  const esCliente = sesion.roles.includes("CLIENTE");
  const [solicitudes, setSolicitudes] = useState<VistaSolicitud[] | null>(null);
  const [errorLista, setErrorLista] = useState<string | null>(null);
  const [idSeleccionada, setIdSeleccionada] = useState<number | null>(null);

  const cargarSolicitudes = useCallback((seleccionar?: number) => {
    llamarApi<VistaSolicitud[]>("/solicitudes-dominio")
      .then((lista) => {
        setSolicitudes(lista);
        setErrorLista(null);
        if (seleccionar !== undefined) setIdSeleccionada(seleccionar);
      })
      .catch((e) => setErrorLista(e instanceof ErrorApi ? e.message : "No pudimos cargar tus solicitudes."));
  }, []);

  useEffect(() => {
    if (esCliente) cargarSolicitudes();
  }, [esCliente, cargarSolicitudes]);

  if (!esCliente) {
    return (
      <EnConstruccion
        titulo="Nueva solicitud de dominio"
        detalle="El registro de solicitudes a nombre de un cliente desde el portal de empleados llegará más adelante. Por ahora la solicitud la registra el cliente desde su cuenta."
      />
    );
  }

  return (
    <div className={styles.distribucion}>
      <FormularioSolicitud alRegistrar={(nueva) => cargarSolicitudes(nueva.id)} />
      <PanelSolicitudes
        solicitudes={solicitudes}
        error={errorLista}
        idSeleccionada={idSeleccionada ?? solicitudes?.[0]?.id ?? null}
        alSeleccionar={setIdSeleccionada}
      />
    </div>
  );
}
