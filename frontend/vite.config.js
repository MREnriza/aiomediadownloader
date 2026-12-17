import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    // In development, forward API calls to the Spring Boot backend on :8080.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
