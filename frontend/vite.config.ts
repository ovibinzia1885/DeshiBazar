import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

const backend = 'http://127.0.0.1:8080'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  // Product pictures and the icon live in the backend. It serves them itself, so they are not copied into the build.
  publicDir: '../src/main/resources/static',
  build: {
    outDir: 'dist',
    copyPublicDir: false,
    // The security policy of the shop does not allow fonts inside the style sheet.
    assetsInlineLimit: 0,
    // Libraries go into their own files, so no file is over 500 kB and they stay cached when the shop's code changes.
    rolldownOptions: {
      output: {
        codeSplitting: {
          groups: [
            { name: 'react', test: /node_modules[\\/](react|react-dom|react-router|scheduler)[\\/]/, priority: 2 },
            { name: 'vendor', test: /node_modules[\\/]/, priority: 1 },
          ],
        },
      },
    },
  },
  server: {
    port: 5173,
    strictPort: true,
    proxy: { '/api': backend, '/uploads': backend, '/oauth2': backend, '/login/oauth2': backend },
  },
})
