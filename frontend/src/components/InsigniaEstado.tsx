import { ETIQUETA_ESTADO, type EstadoSolicitud } from "@/lib/dominios";
import styles from "./InsigniaEstado.module.css";

export function InsigniaEstado({ estado }: { estado: EstadoSolicitud }) {
  return <span className={`${styles.insignia} ${styles[estado]}`}>{ETIQUETA_ESTADO[estado]}</span>;
}
