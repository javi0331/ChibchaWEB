"use client";

import { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { AccesoDenegado } from "@/components/AccesoDenegado";
import { useSesion } from "@/components/ContextoSesion";
import { ErrorApi } from "@/lib/api";
import {
  consultarCatalogo,
  darDeBajaCliente as bajaCliente,
  listarSitios,
  type Catalogo,
  type SitioCliente,
} from "@/lib/clientes";
import { borrarSesion } from "@/lib/sesion";
import { ListaSitios } from "./ListaSitios";
import { FormularioSitio } from "./FormularioSitio";
import styles from "./sitios.module.css";

type Seleccion = { tipo: "nuevo" } | { tipo: "editar"; id: number } | null;

export default function PaginaSitios() {
  const sesion = useSesion();
  const router = useRouter();
  const [sitios, setSitios] = useState<SitioCliente[] | null>(null);
  const [catalogo, setCatalogo] = useState<Catalogo | null>(null);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [seleccion, setSeleccion] = useState<Seleccion>(null);
  const [ofrecerBaja, setOfrecerBaja] = useState(false);
  const [errorBaja, setErrorBaja] = useState<string | null>(null);
  const [procesandoBaja, setProcesandoBaja] = useState(false);
  const esCliente = sesion.roles.includes("CLIENTE");

  const cargar = useCallback(() => {
    Promise.all([listarSitios(), consultarCatalogo()])
      .then(([lista, datosCatalogo]) => {
        setSitios(lista);
        setCatalogo(datosCatalogo);
        setError(null);
      })
      .catch((e) => setError(e instanceof ErrorApi ? e : new ErrorApi(0, "No pudimos cargar tus sitios web.")));
  }, []);

  useEffect(() => {
    if (esCliente) cargar();
  }, [esCliente, cargar]);

  async function confirmarBajaCliente() {
    setProcesandoBaja(true);
    setErrorBaja(null);
    try {
      await bajaCliente();
      borrarSesion();
      router.replace("/login");
    } catch (e) {
      setErrorBaja(e instanceof ErrorApi ? e.message : "No pudimos dar de baja tu cuenta.");
      setProcesandoBaja(false);
    }
  }

  if (!esCliente || error?.estado === 403) {
    return <AccesoDenegado titulo="Mis sitios web" detalle="Error 403: tu rol no tiene permiso para gestionar sitios web." />;
  }

  const sitioEditado =
    seleccion?.tipo === "editar" ? (sitios?.find((s) => s.id === seleccion.id) ?? null) : null;

  return (
    <div className={styles.distribucion}>
      <ListaSitios
        sitios={sitios}
        error={error?.message ?? null}
        idSeleccionado={seleccion?.tipo === "editar" ? seleccion.id : null}
        alSeleccionar={(id) => setSeleccion({ tipo: "editar", id })}
        alCrear={() => setSeleccion({ tipo: "nuevo" })}
        ofrecerBaja={ofrecerBaja}
        procesandoBaja={procesandoBaja}
        errorBaja={errorBaja}
        alConfirmarBajaCliente={confirmarBajaCliente}
        alRechazarBajaCliente={() => setOfrecerBaja(false)}
      />
      {catalogo && seleccion && (
        <FormularioSitio
          key={sitioEditado ? sitioEditado.id : "nuevo"}
          catalogo={catalogo}
          sitio={sitioEditado}
          alCancelar={() => setSeleccion(null)}
          alGuardar={(guardado) => {
            cargar();
            setSeleccion({ tipo: "editar", id: guardado.id });
          }}
          alDarDeBaja={(ultimoSitio) => {
            cargar();
            setSeleccion(null);
            setOfrecerBaja(ultimoSitio);
          }}
        />
      )}
    </div>
  );
}
