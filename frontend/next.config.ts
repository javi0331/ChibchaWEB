import type { NextConfig } from "next";

const urlBackend = process.env.CHIBCHAWEB_BACKEND_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  async rewrites() {
    return [
      {
        source: "/api/:ruta*",
        destination: `${urlBackend}/api/:ruta*`,
      },
    ];
  },
};

export default nextConfig;
