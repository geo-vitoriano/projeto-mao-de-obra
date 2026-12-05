import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// Em desenvolvimento (npm run dev), /api vai para o backend já rodando no docker compose.
// Em produção, quem faz esse papel é o Nginx (nginx.conf).
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': process.env.API_URL || 'http://localhost:8090'
    }
  }
})
