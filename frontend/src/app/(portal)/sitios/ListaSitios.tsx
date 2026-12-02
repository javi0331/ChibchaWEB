import { Icono } from "@/components/Icono";
import { formatearFecha } from "@/lib/dominios";
import { formatearMonto, type SitioCliente } from "@/lib/clientes";
import styles from "./sitios.module.css";

const ETIQUETA_ESTADO: Record<string, string> = {
  ACTIVO: "Activo",
  SUSPENDIDO: "Suspendido",
  DADO_DE_BAJA: "Dado de baja",
};

interface PropiedadesListaSitios {
  sitios: SitioCliente[] | null;
  error: string | null;
  idSeleccionado: number | null;
  alSeleccionar: (id: number) => void;
  alCrear: () => void;
  ofrecerBaja: boolean;
  procesandoBaja: boolean;
  errorBaja: string | null;
  alConfirmarBajaCliente: () => void;
  alRechazarBajaCliente: () => void;
}

export function ListaSitios({
  sitios,
  error,
  idSeleccionado,
  alSeleccionar,
  alCrear,
  ofrecerBaja,
  procesandoBaja,
  errorBaja,
  alConfirmarBajaCliente,
  alRechazarBajaCliente,
}: PropiedadesListaSitios) {
  return (
    <section className={styles.tarjeta}>
      <div className={styles.cabecera}>
        <div>
          <h1>Mis sitios web</h1>
          <p>Selecciona un sitio para editarlo o dar de baja.</p>
        </div>
        <button type="button" className={styles.primario} onClick={alCrear}>
          + Nuevo sitio web
        </button>
      </div>

      {ofrecerBaja && (
        <div className={styles.confirmacion} role="alertdialog" aria-label="Dar de baja la cuenta">
          <strong>Diste de baja tu último sitio web.</strong>
          <span>
            ¿Quieres también dar de baja tu cuenta de cliente? Cerraremos tu sesión y ya no podrás ingresar al portal.
          </span>
          {errorBaja && <span className={styles.alertaError}>{errorBaja}</span>}
          <div className={styles.acciones}>
            <button type="button" className={styles.secundario} onClick={alRechazarBajaCliente} disabled={procesandoBaja}>
              Mantener mi cuenta
            </button>
            <button type="button" className={styles.peligroLleno} onClick={alConfirmarBajaCliente} disabled={procesandoBaja}>
              {procesandoBaja ? "Procesando…" : "Dar de baja mi cuenta"}
            </button>
          </div>
        </div>
      )}

      {error && (
        <div className={styles.alertaError} role="alert">
          <Icono nombre="alerta" tamanio={18} />
          <span>{error}</span>
        </div>
      )}

      {!error && sitios === null && <p className={styles.vacio}>Cargando tus sitios web…</p>}
      {sitios && sitios.length === 0 && <p className={styles.vacio}>Aún no tienes sitios web. Crea el primero.</p>}

      {sitios && sitios.length > 0 && (
        <div className={styles.contenedorTabla}>
          <table className={styles.tabla}>
            <thead>
              <tr>
                <th>Sitio</th>
                <th>Paquete</th>
                <th>Plan</th>
                <th>Plataforma</th>
                <th>Estado</th>
                <th>Valor por periodo</th>
                <th>Próximo cobro</th>
              </tr>
            </thead>
            <tbody>
              {sitios.map((sitio) => (
                <tr
                  key={sitio.id}
                  className={sitio.id === idSeleccionado ? styles.filaSeleccionada : undefined}
                  onClick={() => alSeleccionar(sitio.id)}
                >
                  <td>{sitio.nombre}</td>
                  <td>{sitio.paquete}</td>
                  <td>{sitio.plan}</td>
                  <td>{sitio.plataforma === "UNIX" ? "Unix" : "Windows"}</td>
                  <td>
                    <span className={`${styles.insignia} ${styles[sitio.estado]}`}>
                      {ETIQUETA_ESTADO[sitio.estado] ?? sitio.estado}
                    </span>
                  </td>
                  <td className={styles.sinCorte}>
                    {sitio.valorPeriodo ? formatearMonto(sitio.valorPeriodo.monto, sitio.valorPeriodo.moneda) : "—"}
                  </td>
                  <td className={styles.sinCorte}>{formatearFecha(sitio.fechaProximoCobro)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <div className={styles.aviso}>
        <Icono nombre="alerta" tamanio={18} />
        <span>Al dar de baja un sitio se conserva su historial. Los dominios activos deben trasladarse o cancelarse antes.</span>
      </div>
    </section>
  );
}
