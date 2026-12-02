"use client";

import { useState, type FormEvent } from "react";
import { Icono } from "@/components/Icono";
import { llamarApi } from "@/lib/api";
import { PAISES, limpiarTelefono, mensajeDeError, type RespuestaCreacionDistribuidor } from "@/lib/gestion";
import styles from "../gestion.module.css";

interface Formulario {
  nit: string;
  razonSocial: string;
  nombreContacto: string;
  correo: string;
  telefono: string;
  lineaDireccion: string;
  ciudad: string;
  region: string;
  codigoPostal: string;
  codigoPais: string;
  beneficiarioCheque: string;
  contrasenia: string;
}

const VACIO: Formulario = {
  nit: "",
  razonSocial: "",
  nombreContacto: "",
  correo: "",
  telefono: "",
  lineaDireccion: "",
  ciudad: "",
  region: "",
  codigoPostal: "",
  codigoPais: "CO",
  beneficiarioCheque: "",
  contrasenia: "",
};

export function FormularioDistribuidor({ alCrear }: { alCrear: (id: number) => void }) {
  const [f, setF] = useState<Formulario>(VACIO);
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);

  function cambiar(campo: keyof Formulario, valor: string) {
    setF((actual) => ({ ...actual, [campo]: valor }));
  }

  function validar(): string | null {
    const obligatorios: [string, string][] = [
      [f.nit, "el NIT"],
      [f.razonSocial, "la razón social"],
      [f.nombreContacto, "el nombre de contacto"],
      [f.correo, "el correo"],
      [f.telefono, "el teléfono"],
      [f.lineaDireccion, "la dirección"],
      [f.ciudad, "la ciudad"],
      [f.region, "el departamento o región"],
      [f.beneficiarioCheque, "el beneficiario del cheque"],
      [f.contrasenia, "la contraseña inicial"],
    ];
    const faltante = obligatorios.find(([valor]) => !valor.trim());
    if (faltante) return `Escribe ${faltante[1]}.`;
    if (!/^[0-9]{5,15}(-[0-9])?$/.test(f.nit.trim())) {
      return "El NIT debe tener de 5 a 15 dígitos, con dígito de verificación opcional.";
    }
    if (!/^\+[1-9][0-9]{6,14}$/.test(limpiarTelefono(f.telefono))) {
      return "El teléfono debe llevar indicativo internacional, por ejemplo +573001234567.";
    }
    if (f.codigoPais === "CO" && !/^\d{6}$/.test(f.codigoPostal.trim())) {
      return "El código postal de Colombia tiene 6 dígitos.";
    }
    return null;
  }

  async function crear(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    setError(null);
    setExito(null);
    const problema = validar();
    if (problema) {
      setError(problema);
      return;
    }
    setEnviando(true);
    try {
      const creado = await llamarApi<RespuestaCreacionDistribuidor>("/distribuidores", {
        method: "POST",
        body: JSON.stringify({
          nit: f.nit.trim(),
          razonSocial: f.razonSocial.trim(),
          nombreContacto: f.nombreContacto.trim(),
          correo: f.correo.trim(),
          telefono: limpiarTelefono(f.telefono),
          direccion: {
            lineaDireccion: f.lineaDireccion.trim(),
            ciudad: f.ciudad.trim(),
            region: f.region.trim(),
            codigoPostal: f.codigoPostal.trim(),
            codigoPais: f.codigoPais,
          },
          beneficiarioCheque: f.beneficiarioCheque.trim(),
          contrasenia: f.contrasenia,
        }),
      });
      setExito(
        `Creamos al distribuidor ${creado.razonSocial} en categoría Básico. Usuario de ingreso: ${creado.nombreUsuario}.`,
      );
      setF(VACIO);
      alCrear(creado.id);
    } catch (e) {
      setError(mensajeDeError(e, "No pudimos crear al distribuidor. Inténtalo de nuevo."));
    } finally {
      setF((actual) => ({ ...actual, contrasenia: "" }));
      setEnviando(false);
    }
  }

  return (
    <section className={styles.tarjeta}>
      <header className={styles.encabezado}>
        <h1>
          <Icono nombre="maletin" tamanio={22} />
          Nuevo distribuidor
        </h1>
        <p>Crea el perfil del distribuidor y su cuenta de acceso. Empieza en categoría Básico.</p>
      </header>

      <form onSubmit={crear} className={styles.formulario} noValidate>
        <div className={styles.fila}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              NIT <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="text"
              value={f.nit}
              onChange={(e) => cambiar("nit", e.target.value)}
              placeholder="900123456-7"
              maxLength={17}
              autoComplete="off"
            />
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Razón social <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="text"
              value={f.razonSocial}
              onChange={(e) => cambiar("razonSocial", e.target.value)}
              maxLength={120}
            />
          </label>
        </div>

        <div className={styles.fila}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Nombre de contacto <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="text"
              value={f.nombreContacto}
              onChange={(e) => cambiar("nombreContacto", e.target.value)}
              maxLength={80}
            />
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Correo electrónico <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="email"
              value={f.correo}
              onChange={(e) => cambiar("correo", e.target.value)}
              maxLength={254}
              autoComplete="off"
            />
            <span className={styles.ayuda}>Será su usuario de ingreso</span>
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Teléfono <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="tel"
              value={f.telefono}
              onChange={(e) => cambiar("telefono", e.target.value)}
              placeholder="+57 300 123 4567"
            />
          </label>
        </div>

        <h2 className={styles.subtitulo}>Dirección</h2>
        <div className={styles.fila}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              País <span className={styles.obligatorio}>*</span>
            </span>
            <select value={f.codigoPais} onChange={(e) => cambiar("codigoPais", e.target.value)}>
              {PAISES.map((p) => (
                <option key={p.valor} value={p.valor}>
                  {p.etiqueta}
                </option>
              ))}
            </select>
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Departamento / región <span className={styles.obligatorio}>*</span>
            </span>
            <input type="text" value={f.region} onChange={(e) => cambiar("region", e.target.value)} maxLength={80} />
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Ciudad <span className={styles.obligatorio}>*</span>
            </span>
            <input type="text" value={f.ciudad} onChange={(e) => cambiar("ciudad", e.target.value)} maxLength={80} />
          </label>
        </div>
        <div className={styles.fila}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Dirección <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="text"
              value={f.lineaDireccion}
              onChange={(e) => cambiar("lineaDireccion", e.target.value)}
              maxLength={150}
            />
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Código postal {f.codigoPais === "CO" && <span className={styles.obligatorio}>*</span>}
            </span>
            <input
              type="text"
              value={f.codigoPostal}
              onChange={(e) => cambiar("codigoPostal", e.target.value)}
              maxLength={10}
            />
          </label>
        </div>

        <h2 className={styles.subtitulo}>Pago de comisiones y acceso</h2>
        <div className={styles.fila}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Beneficiario del cheque <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="text"
              value={f.beneficiarioCheque}
              onChange={(e) => cambiar("beneficiarioCheque", e.target.value)}
              maxLength={120}
            />
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Contraseña inicial <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="password"
              value={f.contrasenia}
              onChange={(e) => cambiar("contrasenia", e.target.value)}
              maxLength={128}
              autoComplete="new-password"
            />
          </label>
        </div>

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
            disabled={enviando}
            onClick={() => {
              setF(VACIO);
              setError(null);
              setExito(null);
            }}
          >
            Limpiar
          </button>
          <button type="submit" className={styles.botonPrimario} disabled={enviando}>
            {enviando ? "Creando…" : "Crear distribuidor"}
          </button>
        </div>
      </form>
    </section>
  );
}
