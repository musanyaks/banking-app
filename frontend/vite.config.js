import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// forward API calls to the Spring Boot app, so no CORS setup is needed
export default defineConfig({
  plugins: [react()],
  server: { proxy: { '/api': { target: 'http://localhost:8081', changeOrigin: true, headers: { origin: 'http://localhost:8081' } } } }
});
