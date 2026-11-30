import { fileURLToPath, URL } from 'node:url'

import { defineConfig, loadEnv, type ProxyOptions } from 'vite'
import { configuredUrl } from './src/utils/configuredUrl'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), 'VITE_')
  const origin = configuredUrl(env.VITE_COS_ORIGIN)?.origin
  const proxy: Record<string, ProxyOptions> = {
    '/api': { target: 'http://127.0.0.1:8084', ws: true },
  }
  if (origin) {
    proxy['/cos-image'] = {
      target: origin,
      changeOrigin: true,
      rewrite: (path) => path.replace(/^\/cos-image/, ''),
    }
  }
  return {
    plugins: [vue(), vueDevTools()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: { proxy },
  }
})
