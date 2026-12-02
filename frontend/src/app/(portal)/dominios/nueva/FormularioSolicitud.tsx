"use client";

import { useEffect, useMemo, useState, type FormEvent } from "react";
import { Icono } from "@/components/Icono";
import { useSesion } from "@/components/ContextoSesion";
import { ErrorApi, llamarApi } from "@/lib/api";
import {
  ETIQUETA_CONTACTO,
  formatearTelefono,
  type TipoContacto,
  type TipoSolicitud,
  type VistaRegistrador,
  type VistaSitioWeb,
  type VistaSolicitud,
} from "@/lib/dominios";
import styles from "./nueva.module.css";

interface DatosPersona {
  nombre: string;
  organizacion: string;
  correo: string;
  telefono: string;
}

interface ContactoAdicional extends DatosPersona {
  igualAlTitular: boolean;
}

type TipoAdicional = Exclude<TipoContacto, "TITULAR">;

const TIPOS_ADICIONALES: TipoAdicional[] = ["ADMINISTRATIVO", "TECNICO", "FACTURACION"];
const PERIODOS = Array.from({ length: 10 }, (_, i) => i + 1);
const EXTENSION_PREFERIDA = ".com.co";
const MAXIMO_NOMBRE_CONTACTO = 80;
const PERSONA_VACIA: DatosPersona = { nombre: "", organizacion: "", correo: "", telefono: "" };

function contactosIniciales(): Record<TipoAdicional, ContactoAdicional> {
  return {
    ADMINISTRATIVO: { ...PERSONA_VACIA, igualAlTitular: true },
    TECNICO: { ...PERSONA_VACIA, igualAlTitular: true },
    FACTURACION: { ...PERSONA_VACIA, igualAlTitular: true },
  };
}

interface PropiedadesFormulario {
  alRegistrar: (solicitud: VistaSolicitud) => void;
}

export function FormularioSolicitud({ alRegistrar }: PropiedadesFormulario) {
  const sesion = useSesion();
  const titularInicial: DatosPersona = {
    nombre: sesion.nombreCompleto,
    organizacion: "",
    correo: sesion.correo,
    telefono: formatearTelefono(sesion.telefono),
  };

  const [sitios, setSitios] = useState<VistaSitioWeb[]>([]);
  const [registradores, setRegistradores] = useState<VistaRegistrador[]>([]);
  const [porExtension, setPorExtension] = useState<{ extension: string; lista: VistaRegistrador[] } | null>(null);

  const [tipo, setTipo] = useState<TipoSolicitud>("REGISTRO");
  const [idSitioWeb, setIdSitioWeb] = useState<number | null>(null);
  const [nombre, setNombre] = useState("");
  const [extensionElegida, setExtensionElegida] = useState<string | null>(null);
  const [idRegistradorElegido, setIdRegistradorElegido] = useState<number | null>(null);
  const [periodoAnios, setPeriodoAnios] = useState(1);
  const [codigo, setCodigo] = useState("");
  const [titular, setTitular] = useState<DatosPersona>(titularInicial);
  const [contactos, setContactos] = useState(contactosIniciales);

  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);

  useEffect(() => {
    llamarApi<VistaSitioWeb[]>("/sitios-web/mios").then(setSitios).catch(() => setSitios([]));
    llamarApi<VistaRegistrador[]>("/registradores").then(setRegistradores).catch(() => setRegistradores([]));
  }, []);

  const extensiones = useMemo(
    () => [...new Set(registradores.flatMap((r) => r.extensiones))].sort(),
    [registradores],
  );
  const extension =
    extensionElegida ?? (extensiones.includes(EXTENSION_PREFERIDA) ? EXTENSION_PREFERIDA : extensiones[0] ?? "");

  useEffect(() => {
    if (!extension) return;
    llamarApi<VistaRegistrador[]>(`/registradores?extension=${encodeURIComponent(extension)}`)
      .then((lista) => setPorExtension({ extension, lista }))
      .catch(() => setPorExtension({ extension, lista: [] }));
  }, [extension]);

  const registradoresDeExtension = porExtension?.extension === extension ? porExtension.lista : [];
  const idRegistrador = registradoresDeExtension.some((r) => r.id === idRegistradorElegido)
    ? idRegistradorElegido
    : registradoresDeExtension[0]?.id ?? null;
  const idSitio = idSitioWeb ?? sitios[0]?.id ?? null;
  const esTransferencia = tipo === "TRANSFERENCIA";

  function cambiarContacto(tipoContacto: TipoAdicional, cambios: Partial<ContactoAdicional>) {
    setContactos((actuales) => ({ ...actuales, [tipoContacto]: { ...actuales[tipoContacto], ...cambios } }));
  }

  function limpiar() {
    setTipo("REGISTRO");
    setNombre("");
    setCodigo("");
    setPeriodoAnios(1);
    setTitular(titularInicial);
    setContactos(contactosIniciales());
    setError(null);
  }

  function validar(): string | null {
    if (!nombre.trim()) return "Escribe el nombre de dominio.";
    if (esTransferencia && !codigo.trim()) return "La transferencia requiere el código de autorización.";
    const personas: [string, DatosPersona][] = [
      ["titular", titular],
      ...TIPOS_ADICIONALES.filter((t) => !contactos[t].igualAlTitular).map(
        (t): [string, DatosPersona] => [ETIQUETA_CONTACTO[t].toLowerCase(), contactos[t]],
      ),
    ];
    for (const [etiqueta, persona] of personas) {
      if (!persona.nombre.trim() || !persona.correo.trim() || !persona.telefono.trim()) {
        return `Completa nombre, correo y teléfono del contacto ${etiqueta}.`;
      }
      if (persona.nombre.trim().length > MAXIMO_NOMBRE_CONTACTO) {
        return `El nombre del contacto ${etiqueta} admite hasta ${MAXIMO_NOMBRE_CONTACTO} caracteres.`;
      }
    }
    return null;
  }

  async function registrar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setError(null);
    setExito(null);
    if (idSitio === null || idRegistrador === null) {
      setError("Elige el sitio web y un registrador que maneje la extensión.");
      return;
    }
    const problema = validar();
    if (problema) {
      setError(problema);
      return;
    }
    setEnviando(true);
    try {
      const nueva = await llamarApi<VistaSolicitud>("/solicitudes-dominio", {
        method: "POST",
        body: JSON.stringify({
          tipo,
          idSitioWeb: idSitio,
          nombre: nombre.trim(),
          extension,
          idRegistrador,
          periodoAnios,
          codigoAutorizacion: esTransferencia ? codigo.trim() : null,
          titular,
          contactos: TIPOS_ADICIONALES.map((tipoContacto) => {
            const contacto = contactos[tipoContacto];
            const datos = contacto.igualAlTitular ? titular : contacto;
            return { tipo: tipoContacto, ...datos };
          }),
        }),
      });
      setExito(
        `Registramos la solicitud ${nueva.numero} para ${nueva.nombreDominio}. Queda en estado Registrada hasta que ChibchaWEB la envíe al registrador.`,
      );
      limpiar();
      alRegistrar(nueva);
    } catch (e) {
      setError(e instanceof ErrorApi ? e.message : "No pudimos registrar la solicitud. Inténtalo de nuevo.");
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section className={styles.tarjeta}>
      <header className={styles.encabezadoTarjeta}>
        <h1 className={styles.tituloConIcono}>
          <Icono nombre="globo" tamanio={22} />
          Nueva solicitud de dominio
        </h1>
        <p>ChibchaWEB no registra dominios: envía tu solicitud a un registrador externo y te informa la respuesta.</p>
      </header>

      <form onSubmit={registrar} className={styles.formulario} noValidate>
        <fieldset className={styles.radios}>
          <legend className={styles.oculto}>Tipo de solicitud</legend>
          <label>
            <input
              type="radio"
              name="tipo"
              checked={tipo === "REGISTRO"}
              onChange={() => setTipo("REGISTRO")}
            />
            Registro de dominio nuevo
          </label>
          <label>
            <input
              type="radio"
              name="tipo"
              checked={tipo === "TRANSFERENCIA"}
              onChange={() => setTipo("TRANSFERENCIA")}
            />
            Transferencia desde otro proveedor
          </label>
        </fieldset>

        <div className={styles.filaTres}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Sitio web <span className={styles.obligatorio}>*</span>
            </span>
            <select
              value={idSitio ?? ""}
              onChange={(e) => setIdSitioWeb(Number(e.target.value))}
              disabled={sitios.length === 0}
              required
            >
              {sitios.length === 0 && <option value="">Sin sitios web</option>}
              {sitios.map((sitio) => (
                <option key={sitio.id} value={sitio.id}>
                  {sitio.nombre}
                </option>
              ))}
            </select>
          </label>

          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Nombre de dominio <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="text"
              value={nombre}
              onChange={(e) => setNombre(e.target.value.toLowerCase().replace(/\s/g, ""))}
              placeholder="tiendalaura"
              autoComplete="off"
              spellCheck={false}
              required
            />
          </label>

          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Extensión <span className={styles.obligatorio}>*</span>
            </span>
            <select value={extension} onChange={(e) => setExtensionElegida(e.target.value)} required>
              {extensiones.map((ext) => (
                <option key={ext} value={ext}>
                  {ext}
                </option>
              ))}
            </select>
          </label>
        </div>

        <div className={styles.filaTres}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Registrador <span className={styles.obligatorio}>*</span>
            </span>
            <select
              value={idRegistrador ?? ""}
              onChange={(e) => setIdRegistradorElegido(Number(e.target.value))}
              disabled={registradoresDeExtension.length === 0}
              required
            >
              {registradoresDeExtension.length === 0 && <option value="">Ninguno disponible</option>}
              {registradoresDeExtension.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.nombre}
                </option>
              ))}
            </select>
            <span className={styles.ayuda}>Solo aparecen los que manejan la extensión</span>
          </label>

          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Periodo <span className={styles.obligatorio}>*</span>
            </span>
            <select value={periodoAnios} onChange={(e) => setPeriodoAnios(Number(e.target.value))} required>
              {PERIODOS.map((anios) => (
                <option key={anios} value={anios}>
                  {anios === 1 ? "1 año" : `${anios} años`}
                </option>
              ))}
            </select>
          </label>

          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Código de autorización {esTransferencia && <span className={styles.obligatorio}>*</span>}
            </span>
            <input
              type="text"
              value={esTransferencia ? codigo : ""}
              onChange={(e) => setCodigo(e.target.value)}
              maxLength={50}
              placeholder="Solo para transferencias"
              disabled={!esTransferencia}
              autoComplete="off"
              spellCheck={false}
            />
            <span className={styles.ayuda}>Lo entrega el proveedor actual</span>
          </label>
        </div>

        <h2 className={styles.subtitulo}>Contactos del dominio</h2>

        <div className={styles.filaTitular}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Titular <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="text"
              value={titular.nombre}
              onChange={(e) => setTitular({ ...titular, nombre: e.target.value })}
              maxLength={MAXIMO_NOMBRE_CONTACTO}
              required
            />
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Correo <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="email"
              value={titular.correo}
              onChange={(e) => setTitular({ ...titular, correo: e.target.value })}
              required
            />
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Teléfono <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="tel"
              value={titular.telefono}
              onChange={(e) => setTitular({ ...titular, telefono: e.target.value })}
              placeholder="+57 300 123 4567"
              required
            />
          </label>
        </div>

        <ul className={styles.contactos}>
          {TIPOS_ADICIONALES.map((tipoContacto) => {
            const contacto = contactos[tipoContacto];
            const nombreVisible = contacto.igualAlTitular ? titular.nombre : contacto.nombre || "Sin definir";
            return (
              <li key={tipoContacto}>
                <div className={styles.filaContacto}>
                  <span>
                    <strong>{ETIQUETA_CONTACTO[tipoContacto]}</strong>
                    <span className={styles.nombreContacto}> · {nombreVisible}</span>
                  </span>
                  <label className={styles.casilla}>
                    <input
                      type="checkbox"
                      checked={contacto.igualAlTitular}
                      onChange={(e) => cambiarContacto(tipoContacto, { igualAlTitular: e.target.checked })}
                    />
                    Igual al titular
                  </label>
                </div>
                {!contacto.igualAlTitular && (
                  <div className={styles.filaCuatro}>
                    <input
                      type="text"
                      aria-label={`Nombre del contacto ${ETIQUETA_CONTACTO[tipoContacto]}`}
                      placeholder="Nombre"
                      value={contacto.nombre}
                      onChange={(e) => cambiarContacto(tipoContacto, { nombre: e.target.value })}
                      maxLength={MAXIMO_NOMBRE_CONTACTO}
                    />
                    <input
                      type="text"
                      aria-label={`Organización del contacto ${ETIQUETA_CONTACTO[tipoContacto]}`}
                      placeholder="Organización (opcional)"
                      value={contacto.organizacion}
                      onChange={(e) => cambiarContacto(tipoContacto, { organizacion: e.target.value })}
                    />
                    <input
                      type="email"
                      aria-label={`Correo del contacto ${ETIQUETA_CONTACTO[tipoContacto]}`}
                      placeholder="Correo"
                      value={contacto.correo}
                      onChange={(e) => cambiarContacto(tipoContacto, { correo: e.target.value })}
                    />
                    <input
                      type="tel"
                      aria-label={`Teléfono del contacto ${ETIQUETA_CONTACTO[tipoContacto]}`}
                      placeholder="+57 300 000 0000"
                      value={contacto.telefono}
                      onChange={(e) => cambiarContacto(tipoContacto, { telefono: e.target.value })}
                    />
                  </div>
                )}
              </li>
            );
          })}
        </ul>

        {error && (
          <div className={styles.alertaError} role="alert">
            <Icono nombre="alerta" tamanio={20} />
            <span>{error}</span>
          </div>
        )}
        {exito && (
          <div className={styles.alertaExito} role="status">
            <Icono nombre="informacion" tamanio={20} />
            <span>{exito}</span>
          </div>
        )}

        <div className={styles.botones}>
          <button
            type="button"
            className={styles.botonSecundario}
            onClick={() => {
              limpiar();
              setExito(null);
            }}
            disabled={enviando}
          >
            Cancelar
          </button>
          <button type="submit" className={styles.botonPrimario} disabled={enviando}>
            <Icono nombre="enviar" tamanio={18} />
            {enviando ? "Registrando…" : "Registrar solicitud"}
          </button>
        </div>
      </form>
    </section>
  );
}
