"use client";

import { useState, type FormEvent } from "react";
import { Icono } from "@/components/Icono";
import { llamarApi } from "@/lib/api";
import { NIVELES_SOPORTE } from "@/lib/tickets";
import {
  ETIQUETA_ROL_EMPLEADO,
  TIPOS_DOCUMENTO,
  hoyIso,
  limpiarTelefono,
  mensajeDeError,
  type RespuestaCreacionEmpleado,
} from "@/lib/gestion";
import styles from "../gestion.module.css";

type TipoAlta = "EMPLEADO" | "RESPONSABLE_FINANCIERO" | "AGENTE_SOPORTE" | "ADMINISTRADOR";

interface Formulario {
  tipoDocumento: string;
  numeroDocumento: string;
  nombres: string;
  apellidos: string;
  correo: string;
  telefono: string;
  cargo: string;
  area: string;
  especialidad: string;
  idNivel: string;
  fechaIngreso: string;
  contrasenia: string;
}

const VACIO: Formulario = {
  tipoDocumento: "CC",
  numeroDocumento: "",
  nombres: "",
  apellidos: "",
  correo: "",
  telefono: "",
  cargo: "",
  area: "",
  especialidad: "",
  idNivel: String(NIVELES_SOPORTE[0].id),
  fechaIngreso: hoyIso(),
  contrasenia: "",
};

const TIPOS_ALTA: TipoAlta[] = ["EMPLEADO", "RESPONSABLE_FINANCIERO", "AGENTE_SOPORTE", "ADMINISTRADOR"];

const CARGOS_SUGERIDOS = [
  "Analista",
  "Asistente administrativo",
  "Asesor comercial",
  "Contador",
  "Coordinador",
  "Auxiliar de tesorería",
  "Administrador de sistemas",
];

interface PropiedadesFormulario {
  alCrear: () => void;
}

export function FormularioEmpleado({ alCrear }: PropiedadesFormulario) {
  const [tipoAlta, setTipoAlta] = useState<TipoAlta>("EMPLEADO");
  const [f, setF] = useState<Formulario>(VACIO);
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [exito, setExito] = useState<string | null>(null);
  const esAgente = tipoAlta === "AGENTE_SOPORTE";

  function cambiar(campo: keyof Formulario, valor: string) {
    setF((actual) => ({ ...actual, [campo]: valor }));
  }

  function validar(): string | null {
    const obligatorios: [string, string][] = [
      [f.numeroDocumento, "el número de documento"],
      [f.nombres, "los nombres"],
      [f.apellidos, "los apellidos"],
      [f.correo, "el correo"],
      [f.telefono, "el teléfono"],
      [f.area, "el área"],
      [esAgente ? f.especialidad : f.cargo, esAgente ? "la especialidad" : "el cargo"],
      [f.fechaIngreso, "la fecha de ingreso"],
      [f.contrasenia, "la contraseña inicial"],
    ];
    const faltante = obligatorios.find(([valor]) => !valor.trim());
    if (faltante) return `Escribe ${faltante[1]}.`;
    if (!/^\+[1-9][0-9]{6,14}$/.test(limpiarTelefono(f.telefono))) {
      return "El teléfono debe llevar indicativo internacional, por ejemplo +573001234567.";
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
    const base = {
      tipoDocumento: f.tipoDocumento,
      numeroDocumento: f.numeroDocumento.trim(),
      nombres: f.nombres.trim(),
      apellidos: f.apellidos.trim(),
      correo: f.correo.trim(),
      telefono: limpiarTelefono(f.telefono),
      area: f.area.trim(),
      fechaIngreso: f.fechaIngreso,
      contrasenia: f.contrasenia,
    };
    try {
      const creado = await llamarApi<RespuestaCreacionEmpleado>(
        esAgente ? "/empleados/agentes-soporte" : "/empleados",
        {
          method: "POST",
          body: JSON.stringify(
            esAgente
              ? { ...base, especialidad: f.especialidad.trim(), idNivel: Number(f.idNivel) }
              : { ...base, cargo: f.cargo.trim(), rol: tipoAlta },
          ),
        },
      );
      setExito(
        `Creamos a ${creado.nombres} ${creado.apellidos} con el rol ${ETIQUETA_ROL_EMPLEADO[creado.rol] ?? creado.rol}. Usuario de ingreso: ${creado.nombreUsuario}.`,
      );
      setF({ ...VACIO, fechaIngreso: hoyIso() });
      alCrear();
    } catch (e) {
      setError(mensajeDeError(e, "No pudimos crear al empleado. Inténtalo de nuevo."));
    } finally {
      setF((actual) => ({ ...actual, contrasenia: "" }));
      setEnviando(false);
    }
  }

  return (
    <section className={styles.tarjeta}>
      <header className={styles.encabezado}>
        <h1>
          <Icono nombre="gafete" tamanio={22} />
          Nuevo empleado
        </h1>
        <p>Registra al empleado y crea su cuenta de acceso con una contraseña inicial.</p>
      </header>

      <form onSubmit={crear} className={styles.formulario} noValidate>
        <div className={styles.fila}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Rol en el sistema <span className={styles.obligatorio}>*</span>
            </span>
            <select value={tipoAlta} onChange={(e) => setTipoAlta(e.target.value as TipoAlta)}>
              {TIPOS_ALTA.map((tipo) => (
                <option key={tipo} value={tipo}>
                  {ETIQUETA_ROL_EMPLEADO[tipo]}
                </option>
              ))}
            </select>
            <span className={styles.ayuda}>Define qué podrá hacer al ingresar; se crea su cuenta con este rol.</span>
          </label>
        </div>

        <div className={styles.fila}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Tipo de documento <span className={styles.obligatorio}>*</span>
            </span>
            <select value={f.tipoDocumento} onChange={(e) => cambiar("tipoDocumento", e.target.value)}>
              {TIPOS_DOCUMENTO.map((t) => (
                <option key={t.valor} value={t.valor}>
                  {t.etiqueta}
                </option>
              ))}
            </select>
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Número de documento <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="text"
              value={f.numeroDocumento}
              onChange={(e) => cambiar("numeroDocumento", e.target.value)}
              maxLength={20}
              autoComplete="off"
            />
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Fecha de ingreso <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="date"
              value={f.fechaIngreso}
              max={hoyIso()}
              onChange={(e) => cambiar("fechaIngreso", e.target.value)}
            />
          </label>
        </div>

        <div className={styles.fila}>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Nombres <span className={styles.obligatorio}>*</span>
            </span>
            <input type="text" value={f.nombres} onChange={(e) => cambiar("nombres", e.target.value)} maxLength={80} />
          </label>
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Apellidos <span className={styles.obligatorio}>*</span>
            </span>
            <input
              type="text"
              value={f.apellidos}
              onChange={(e) => cambiar("apellidos", e.target.value)}
              maxLength={80}
            />
          </label>
        </div>

        <div className={styles.fila}>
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

        <div className={styles.fila}>
          {!esAgente && (
            <label className={styles.campo}>
              <span className={styles.etiqueta}>
                Cargo <span className={styles.obligatorio}>*</span>
              </span>
              <input
                type="text"
                list="cargos-sugeridos"
                value={f.cargo}
                onChange={(e) => cambiar("cargo", e.target.value)}
                maxLength={60}
              />
              <datalist id="cargos-sugeridos">
                {CARGOS_SUGERIDOS.map((c) => (
                  <option key={c} value={c} />
                ))}
              </datalist>
              <span className={styles.ayuda}>Descriptivo: elige una sugerencia o escribe otro</span>
            </label>
          )}
          {esAgente && (
            <label className={styles.campo}>
              <span className={styles.etiqueta}>
                Especialidad <span className={styles.obligatorio}>*</span>
              </span>
              <input
                type="text"
                value={f.especialidad}
                onChange={(e) => cambiar("especialidad", e.target.value)}
                maxLength={60}
              />
            </label>
          )}
          {esAgente && (
            <label className={styles.campo}>
              <span className={styles.etiqueta}>
                Nivel inicial <span className={styles.obligatorio}>*</span>
              </span>
              <select value={f.idNivel} onChange={(e) => cambiar("idNivel", e.target.value)}>
                {NIVELES_SOPORTE.map((n) => (
                  <option key={n.id} value={n.id}>
                    {n.codigo} · {n.nombre}
                  </option>
                ))}
              </select>
            </label>
          )}
          <label className={styles.campo}>
            <span className={styles.etiqueta}>
              Área <span className={styles.obligatorio}>*</span>
            </span>
            <input type="text" value={f.area} onChange={(e) => cambiar("area", e.target.value)} maxLength={60} />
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
              setF({ ...VACIO, fechaIngreso: hoyIso() });
              setError(null);
              setExito(null);
            }}
          >
            Limpiar
          </button>
          <button type="submit" className={styles.botonPrimario} disabled={enviando}>
            {enviando ? "Creando…" : "Crear empleado"}
          </button>
        </div>
      </form>
    </section>
  );
}
