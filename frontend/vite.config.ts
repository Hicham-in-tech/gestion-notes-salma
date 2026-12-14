import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// En developpement, /api est redirige vers l'API Gateway (aucun probleme CORS).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": { target: process.env.GATEWAY_URL ?? "http://localhost:8080", changeOrigin: true },
    },
  },
});
