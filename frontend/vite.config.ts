import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    // Em desenvolvimento, o Vite repassa /api para o Spring Boot.
    // Para o navegador tudo vem da mesma origem (localhost:5173): o cookie
    // de sessão funciona e não precisamos liberar CORS no back-end.
    // Outra API (ex.: outra porta) com: API_URL=http://localhost:8081 npm run dev
    proxy: {
      '/api': process.env.API_URL ?? 'http://localhost:8080',
    },
  },
})
