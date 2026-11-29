import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueJsx(),
  ],
  server: {
    host: '127.0.0.1', port: 5173,
    proxy: { '/api': { target: 'http://127.0.0.1:1000', changeOrigin: true, rewrite: path => path.replace(/^\/api/, '') } }
  },
  preview: {
    host: '127.0.0.1', port: 5173,
    proxy: { '/api': { target: 'http://127.0.0.1:1000', changeOrigin: true, rewrite: path => path.replace(/^\/api/, '') } }
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  }
})
