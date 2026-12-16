import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In dev, the browser calls /api on the Vite server, which forwards to Spring Boot.
// Same origin for the browser, so no CORS setup is needed in the backend.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.js'],
  },
});
