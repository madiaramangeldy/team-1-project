import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Әзірлеу кезінде (npm run dev) /api/... сұраулары Spring Boot-қа (8080) жіберіледі.
// Сондықтан браузерде CORS мәселесі болмайды.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
});
