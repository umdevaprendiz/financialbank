import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

// Testes do front (npm test): componentes num DOM simulado (jsdom), sem navegador nem API.
export default defineConfig({
  plugins: [react()],
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    include: ['src/**/*.test.{ts,tsx}'],
    restoreMocks: true,
  },
})
