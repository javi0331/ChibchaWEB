export const AYUDAS = {
  telefono: "Con indicativo del país",
  telefonoEjemplo: "+57 300 123 4567",
  correo: "Será tu usuario de ingreso",
  codigoPostal: "Opcional; se exige solo si el país lo usa",
  numeroTarjetaEjemplo: "4111 1111 1111 1111",
};

export function ayudaFranquicia(franquicia: string | null | undefined): string | undefined {
  return franquicia ? `Franquicia detectada: ${franquicia}` : undefined;
}
