import type { Metadata } from "next";
import { Inter } from "next/font/google";
import "./globals.css";

const inter = Inter({
  variable: "--fuente-inter",
  subsets: ["latin"],
});

export const metadata: Metadata = {
  title: "ChibchaWEB · Portal de autoservicio",
  description: "Hospedaje web para Colombia y la región",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="es" className={inter.variable}>
      <body>{children}</body>
    </html>
  );
}
