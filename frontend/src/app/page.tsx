"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { leerSesion } from "@/lib/sesion";

export default function PaginaRaiz() {
  const router = useRouter();

  useEffect(() => {
    router.replace(leerSesion() ? "/inicio" : "/login");
  }, [router]);

  return null;
}
