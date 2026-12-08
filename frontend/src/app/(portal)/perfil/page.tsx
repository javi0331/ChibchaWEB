"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { useRouter } from "next/navigation";
import { AccesoDenegado } from "@/components/AccesoDenegado";
import { useSesion } from "@/components/ContextoSesion";
import { Icono } from "@/components/Icono";
import { ErrorApi } from "@/lib/api";
import { detectarFranquicia, pasaLuhn } from "@/lib/autenticacion";
import { AYUDAS, ayudaFranquicia } from "@/lib/ayudasFormulario";
import {
  actualizarDatosPersonales,
  actualizarDireccion,
  agregarTarjeta,
  consultarPerfil,
  darDeBajaCliente,
  normalizarNumeroTarjeta,
  retirarTarjeta,
  type VistaPerfil,
} from "@/lib/clientes";
import { borrarSesion } from "@/lib/sesion";
import estilosComunes from "../sitios/sitios.module.css";
import styles from "./perfil.module.css";

const FRANQUICIAS = ["VISA", "MASTERCARD", "DINERS"];

function mensajeDe(e: unknown, defecto: string): string {
  return e instanceof ErrorApi ? e.message : defecto;
}

function Mensajes({ error, exito }: { error: string | null; exito: string | null }) {
  return (
    <>
      {error && (
        <div className={estilosComunes.alertaError} role="alert">
          <Icono nombre="alerta" tamanio={18} />
          <span>{error}</span>
        </div>
      )}
      {exito && (
        <div className={estilosComunes.alertaExito} role="status">
          <span>{exito}</span>
        </div>
      )}
    </>
  );
}

function Campo({
  id,
  etiqueta,
  valor,
  alCambiar,
  deshabilitado,
  completo,
  tipo = "text",
  ayuda,
  ejemplo,
}: {
  id: string;
  etiqueta: string;
  valor: string;
  alCambiar?: (valor: string) => void;
  deshabilitado?: boolean;
  completo?: boolean;
  tipo?: string;
  ayuda?: string;
  ejemplo?: string;
}) {
  return (
    <div className={`${estilosComunes.campo} ${completo ? styles.completo : ""}`}>
      <label htmlFor={id}>{etiqueta}</label>
      <input
        id={id}
        type={tipo}
        value={valor}
        onChange={(e) => alCambiar?.(e.target.value)}
        placeholder={ejemplo}
        disabled={deshabilitado}
        autoComplete="off"
      />
      {ayuda && <span className={styles.ayuda}>{ayuda}</span>}
    </div>
  );
}

function SeccionDatos({ perfil, alActualizar }: { perfil: VistaPerfil; alActualizar: (p: VistaPerfil) => void }) {
  const [nombres, setNombres] = useState(perfil.nombres);
  const [apellidos, setApellidos] = useState(perfil.apellidos ?? "");
  const [telefono, setTelefono] = useState(perfil.telefono ?? "");
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  async function guardar(evento: FormEvent) {
    evento.preventDefault();
    setError(null);
    setExito(null);
    if (nombres.trim() === "") {
      setError("Escribe tus nombres.");
      return;
    }
    setEnviando(true);
    try {
      alActualizar(await actualizarDatosPersonales({ nombres, apellidos, telefono: telefono.trim() }));
      setExito("Datos actualizados.");
    } catch (e) {
      setError(mensajeDe(e, "No pudimos actualizar tus datos."));
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section className={estilosComunes.tarjeta}>
      <div className={estilosComunes.cabecera}>
        <div>
          <h1>Mi perfil</h1>
          <p className={styles.lectura}>
            {perfil.tipoDocumento} {perfil.numeroDocumento} · {perfil.correo}
          </p>
        </div>
      </div>
      <form className={estilosComunes.formulario} onSubmit={guardar} noValidate>
        <div className={styles.rejilla}>
          <Campo id="nombres" etiqueta="Nombres *" valor={nombres} alCambiar={setNombres} deshabilitado={enviando} />
          <Campo id="apellidos" etiqueta="Apellidos" valor={apellidos} alCambiar={setApellidos} deshabilitado={enviando} />
          <Campo id="telefono" etiqueta="Teléfono" valor={telefono} alCambiar={setTelefono} deshabilitado={enviando} tipo="tel" ayuda={AYUDAS.telefono} ejemplo={AYUDAS.telefonoEjemplo} />
        </div>
        <Mensajes error={error} exito={exito} />
        <div className={estilosComunes.acciones}>
          <button type="submit" className={estilosComunes.primario} disabled={enviando}>
            {enviando ? "Guardando…" : "Guardar datos"}
          </button>
        </div>
      </form>
    </section>
  );
}

function SeccionDireccion({ perfil, alActualizar }: { perfil: VistaPerfil; alActualizar: (p: VistaPerfil) => void }) {
  const [direccion, setDireccion] = useState(perfil.direccion);
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const poner = (campo: keyof typeof direccion) => (valor: string) => setDireccion({ ...direccion, [campo]: valor });

  async function guardar(evento: FormEvent) {
    evento.preventDefault();
    setError(null);
    setExito(null);
    setEnviando(true);
    try {
      alActualizar(await actualizarDireccion(direccion));
      setExito("Dirección actualizada.");
    } catch (e) {
      setError(mensajeDe(e, "No pudimos actualizar tu dirección."));
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section className={estilosComunes.tarjeta}>
      <div className={estilosComunes.cabecera}>
        <h2>Dirección</h2>
      </div>
      <form className={estilosComunes.formulario} onSubmit={guardar} noValidate>
        <div className={styles.rejilla}>
          <Campo id="linea" etiqueta="Dirección" valor={direccion.lineaDireccion} alCambiar={poner("lineaDireccion")} deshabilitado={enviando} completo />
          <Campo id="ciudad" etiqueta="Ciudad" valor={direccion.ciudad} alCambiar={poner("ciudad")} deshabilitado={enviando} />
          <Campo id="region" etiqueta="Departamento o región" valor={direccion.region} alCambiar={poner("region")} deshabilitado={enviando} />
          <Campo id="postal" etiqueta="Código postal" valor={direccion.codigoPostal} alCambiar={poner("codigoPostal")} deshabilitado={enviando} ayuda={AYUDAS.codigoPostal} />
          <Campo id="pais" etiqueta="País (código)" valor={direccion.codigoPais} alCambiar={poner("codigoPais")} deshabilitado={enviando} />
        </div>
        <Mensajes error={error} exito={exito} />
        <div className={estilosComunes.acciones}>
          <button type="submit" className={estilosComunes.primario} disabled={enviando}>
            {enviando ? "Guardando…" : "Guardar dirección"}
          </button>
        </div>
      </form>
    </section>
  );
}

function SeccionTarjetas({ perfil, alActualizar }: { perfil: VistaPerfil; alActualizar: (p: VistaPerfil) => void }) {
  const [agregando, setAgregando] = useState(false);
  const [franquicia, setFranquicia] = useState(FRANQUICIAS[0]!);
  const [numero, setNumero] = useState("");
  const [titular, setTitular] = useState("");
  const [mes, setMes] = useState("");
  const [anio, setAnio] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  function cambiarNumero(valor: string) {
    setNumero(valor);
    const detectada = detectarFranquicia(normalizarNumeroTarjeta(valor));
    if (detectada) setFranquicia(detectada);
  }

  async function agregar(evento: FormEvent) {
    evento.preventDefault();
    setError(null);
    setExito(null);
    const limpio = normalizarNumeroTarjeta(numero);
    if (!/^\d{13,19}$/.test(limpio)) {
      setError("El número de tarjeta debe tener entre 13 y 19 dígitos.");
      return;
    }
    const detectada = detectarFranquicia(limpio);
    if (!detectada) {
      setError("Prefijo no válido: solo VISA, MASTERCARD o DINERS.");
      return;
    }
    if (!pasaLuhn(limpio)) {
      setError("El número de tarjeta no es válido.");
      return;
    }
    const mesNumero = Number(mes);
    const anioNumero = Number(anio);
    if (!Number.isInteger(mesNumero) || mesNumero < 1 || mesNumero > 12 || !Number.isInteger(anioNumero) || anioNumero < 2000) {
      setError("Indica un mes (1 a 12) y un año de vencimiento válidos.");
      return;
    }
    if (titular.trim() === "") {
      setError("Escribe el nombre del titular tal como aparece en la tarjeta.");
      return;
    }
    setEnviando(true);
    try {
      alActualizar(
        await agregarTarjeta({
          franquicia: detectada,
          numero: limpio,
          nombreTitular: titular.trim(),
          mesVencimiento: mesNumero,
          anioVencimiento: anioNumero,
        }),
      );
      setNumero("");
      setTitular("");
      setMes("");
      setAnio("");
      setAgregando(false);
      setExito("Tarjeta agregada.");
    } catch (e) {
      setError(mensajeDe(e, "No pudimos agregar la tarjeta."));
    } finally {
      setEnviando(false);
    }
  }

  async function retirar(id: number) {
    setError(null);
    setExito(null);
    setEnviando(true);
    try {
      alActualizar(await retirarTarjeta(id));
      setExito("Tarjeta retirada.");
    } catch (e) {
      setError(mensajeDe(e, "No pudimos retirar la tarjeta."));
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section className={estilosComunes.tarjeta}>
      <div className={estilosComunes.cabecera}>
        <h2>Tarjetas de crédito</h2>
        {!agregando && (
          <button type="button" className={estilosComunes.secundario} onClick={() => setAgregando(true)}>
            + Agregar tarjeta
          </button>
        )}
      </div>

      {perfil.tarjetas.length === 0 ? (
        <p className={estilosComunes.vacio}>No tienes tarjetas registradas.</p>
      ) : (
        <ul className={styles.lista}>
          {perfil.tarjetas.map((t) => (
            <li key={t.id} className={styles.tarjetaItem}>
              <span>
                <strong>{t.franquicia}</strong> {t.numero}
                <small>
                  {t.nombreTitular} · vence {String(t.mesVencimiento).padStart(2, "0")}/{t.anioVencimiento}
                </small>
              </span>
              <button type="button" className={estilosComunes.peligro} onClick={() => retirar(t.id)} disabled={enviando}>
                Retirar
              </button>
            </li>
          ))}
        </ul>
      )}

      {agregando && (
        <form className={estilosComunes.formulario} onSubmit={agregar} noValidate autoComplete="off">
          <div className={styles.rejilla}>
            <div className={estilosComunes.campo}>
              <label htmlFor="franquicia">Franquicia</label>
              <select id="franquicia" value={franquicia} onChange={(e) => setFranquicia(e.target.value)} disabled={enviando}>
                {FRANQUICIAS.map((f) => (
                  <option key={f} value={f}>
                    {f}
                  </option>
                ))}
              </select>
            </div>
            <Campo id="numeroTarjeta" etiqueta="Número de tarjeta" valor={numero} alCambiar={cambiarNumero} deshabilitado={enviando} ayuda={ayudaFranquicia(detectarFranquicia(normalizarNumeroTarjeta(numero)))} ejemplo={AYUDAS.numeroTarjetaEjemplo} />
            <Campo id="titularTarjeta" etiqueta="Nombre del titular" valor={titular} alCambiar={setTitular} deshabilitado={enviando} completo />
            <Campo id="mesTarjeta" etiqueta="Mes de vencimiento (MM)" valor={mes} alCambiar={setMes} deshabilitado={enviando} />
            <Campo id="anioTarjeta" etiqueta="Año de vencimiento (AAAA)" valor={anio} alCambiar={setAnio} deshabilitado={enviando} />
          </div>
          <div className={estilosComunes.acciones}>
            <button type="button" className={estilosComunes.secundario} onClick={() => setAgregando(false)} disabled={enviando}>
              Cancelar
            </button>
            <button type="submit" className={estilosComunes.primario} disabled={enviando}>
              {enviando ? "Guardando…" : "Guardar tarjeta"}
            </button>
          </div>
        </form>
      )}
      <Mensajes error={error} exito={exito} />
    </section>
  );
}

function SeccionBaja() {
  const router = useRouter();
  const [confirmando, setConfirmando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  async function darDeBaja() {
    setError(null);
    setEnviando(true);
    try {
      await darDeBajaCliente();
      borrarSesion();
      router.replace("/login");
    } catch (e) {
      setError(mensajeDe(e, "No pudimos dar de baja tu cuenta."));
      setEnviando(false);
    }
  }

  return (
    <section className={estilosComunes.tarjeta}>
      <div className={estilosComunes.cabecera}>
        <div>
          <h2>Dar de baja mi cuenta</h2>
          <p className={styles.lectura}>Cierra tu cuenta de cliente. Primero debes dar de baja tus sitios web.</p>
        </div>
      </div>
      {confirmando ? (
        <div className={estilosComunes.confirmacion} role="alertdialog" aria-label="Confirmar baja de la cuenta">
          <strong>¿Seguro que quieres dar de baja tu cuenta?</strong>
          <span>Cerraremos tu sesión y ya no podrás ingresar al portal.</span>
          <Mensajes error={error} exito={null} />
          <div className={estilosComunes.acciones}>
            <button type="button" className={estilosComunes.secundario} onClick={() => setConfirmando(false)} disabled={enviando}>
              Cancelar
            </button>
            <button type="button" className={estilosComunes.peligroLleno} onClick={darDeBaja} disabled={enviando}>
              {enviando ? "Procesando…" : "Sí, dar de baja mi cuenta"}
            </button>
          </div>
        </div>
      ) : (
        <div className={estilosComunes.acciones}>
          <button type="button" className={estilosComunes.peligro} onClick={() => setConfirmando(true)}>
            Dar de baja mi cuenta
          </button>
        </div>
      )}
    </section>
  );
}

export default function PaginaPerfil() {
  const sesion = useSesion();
  const esCliente = sesion.roles.includes("CLIENTE");
  const [perfil, setPerfil] = useState<VistaPerfil | null>(null);
  const [error, setError] = useState<ErrorApi | null>(null);

  const cargar = useCallback(() => {
    consultarPerfil()
      .then((datos) => {
        setPerfil(datos);
        setError(null);
      })
      .catch((e) => setError(e instanceof ErrorApi ? e : new ErrorApi(0, "No pudimos cargar tu perfil.")));
  }, []);

  useEffect(() => {
    if (esCliente) cargar();
  }, [esCliente, cargar]);

  if (!esCliente || error?.estado === 403) {
    return <AccesoDenegado titulo="Mi perfil" detalle="Error 403: tu rol no tiene perfil de cliente." />;
  }
  if (error) {
    return (
      <div className={estilosComunes.alertaError} role="alert">
        <Icono nombre="alerta" tamanio={18} />
        <span>{error.message}</span>
      </div>
    );
  }
  if (!perfil) {
    return <p className={estilosComunes.vacio}>Cargando tu perfil…</p>;
  }

  return (
    <div className={styles.pagina}>
      <SeccionDatos perfil={perfil} alActualizar={setPerfil} />
      <SeccionDireccion perfil={perfil} alActualizar={setPerfil} />
      <SeccionTarjetas perfil={perfil} alActualizar={setPerfil} />
      <SeccionBaja />
    </div>
  );
}
