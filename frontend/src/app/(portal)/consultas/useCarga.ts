import { useEffect, useState } from "react";
import { ErrorApi, llamarApi } from "@/lib/api";
import { mensajeDeError } from "@/lib/gestion";

interface EstadoCarga<T> {
  ruta: string;
  datos: T | null;
  error: string | null;
  estado: number | null;
}

export interface ResultadoCarga<T> {
  datos: T | null;
  error: string | null;
  estado: number | null;
  cargando: boolean;
}

export function useCarga<T>(ruta: string | null, respaldo: string): ResultadoCarga<T> {
  const [resultado, setResultado] = useState<EstadoCarga<T> | null>(null);

  useEffect(() => {
    if (ruta === null) return;
    let vigente = true;
    llamarApi<T>(ruta)
      .then((datos) => {
        if (vigente) setResultado({ ruta, datos, error: null, estado: null });
      })
      .catch((e: unknown) => {
        if (vigente) {
          const estado = e instanceof ErrorApi ? e.estado : null;
          setResultado({ ruta, datos: null, error: mensajeDeError(e, respaldo), estado });
        }
      });
    return () => {
      vigente = false;
    };
  }, [ruta, respaldo]);

  const actual = resultado !== null && resultado.ruta === ruta ? resultado : null;
  return {
    datos: actual?.datos ?? null,
    error: actual?.error ?? null,
    estado: actual?.estado ?? null,
    cargando: ruta !== null && actual === null,
  };
}
