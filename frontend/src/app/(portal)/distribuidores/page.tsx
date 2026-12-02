"use client";

import { useState } from "react";
import { useSesion } from "@/components/ContextoSesion";
import { EnConstruccion } from "@/components/EnConstruccion";
import { tieneAlgunRol } from "@/lib/sesion";
import { FormularioDistribuidor } from "./FormularioDistribuidor";
import { ListaDistribuidores } from "./ListaDistribuidores";
import styles from "../gestion.module.css";

export default function PaginaDistribuidores() {
  const sesion = useSesion();
  const [version, setVersion] = useState(0);
  const [idSeleccionado, setIdSeleccionado] = useState<number | null>(null);

  if (!tieneAlgunRol(sesion, "EMPLEADO", "ADMINISTRADOR", "RESPONSABLE_FINANCIERO")) {
    return <EnConstruccion titulo="Distribuidores" detalle="" rolRequerido="EMPLEADO" />;
  }

  return (
    <div className={styles.pagina}>
      <FormularioDistribuidor
        alCrear={(id) => {
          setVersion((v) => v + 1);
          setIdSeleccionado(id);
        }}
      />
      <ListaDistribuidores version={version} idSeleccionado={idSeleccionado} alSeleccionar={setIdSeleccionado} />
    </div>
  );
}
