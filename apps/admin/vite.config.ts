/// <reference types="vitest/config" />
import path from "node:path"
import tailwindcss from "@tailwindcss/vite"
import react from "@vitejs/plugin-react"
import { defineConfig } from "vite"

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: { alias: { "@": path.resolve(import.meta.dirname, "src") } },
  build: { chunkSizeWarningLimit: 800 },
  server: {
    port: 5174,
    // Same origin as the API, like apps/web (refresh cookie).
    proxy: { "/api": { target: process.env.API_PROXY_TARGET ?? "http://localhost:8080" } },
  },
  test: { environment: "jsdom" },
})
