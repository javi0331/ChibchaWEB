"use client";

import { createContext, useContext } from "react";
import type { DatosSesion } from "@/lib/sesion";

export const ContextoSesion = createContext<DatosSesion | null>(null);

export function useSesion(): DatosSesion {
  const sesion = useContext(ContextoSesion);
  if (!sesion) {
    throw new Error("useSesion debe usarse dentro del layout autenticado.");
  }
  return sesion;
}
