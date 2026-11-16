"use client";

import { Icono } from "./Icono";
import { useSesion } from "./ContextoSesion";
import type { Rol } from "@/lib/sesion";
import styles from "./EnConstruccion.module.css";

interface PropiedadesEnConstruccion {
  titulo: string;
  detalle: string;
  rolRequerido?: Rol;
}

export function EnConstruccion({ titulo, detalle, rolRequerido }: PropiedadesEnConstruccion) {
  const sesion = useSesion();
  const sinPermiso = rolRequerido !== undefined && !sesion.roles.includes(rolRequerido);

  return (
    <section className={styles.tarjeta}>
      <span className={styles.icono}>
        <Icono nombre={sinPermiso ? "escudo" : "informacion"} tamanio={24} />
      </span>
      <h1>{titulo}</h1>
      <p>{sinPermiso ? "Tu rol no tiene acceso a esta opción." : detalle}</p>
    </section>
  );
}
