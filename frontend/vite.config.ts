import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Em dev o front chama /api na própria origem (localhost:5173) e o Vite repassa para a
    // API, como o nginx faz em produção. Sem CORS e com o cookie de sessão funcionando igual.
    // changeOrigin: false mantém o Host do navegador (localhost:5173), como o nginx faz com
    // "Host $host". Com a forma curta ('/api': url) o Vite troca o Host pelo da API e ela passa
    // a ver toda requisição como de outra origem, recusando POST/PUT com "Invalid CORS request"
    // quando APP_CORS_ALLOWED_ORIGINS do .env não inclui o 5173.
    proxy: {
      '/api': { target: process.env.API_PROXY_TARGET ?? 'http://localhost:8080', changeOrigin: false },
    },
  },
})
