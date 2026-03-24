import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
import { resolve } from 'path'

const elementPlusResolver = ElementPlusResolver({
  importStyle: 'css',
})

export default defineConfig({
  plugins: [
    vue(),
    AutoImport({
      resolvers: [elementPlusResolver],
    }),
    Components({
      resolvers: [elementPlusResolver],
    }),
  ],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
    },
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          const normalizedId = id.replace(/\\/g, '/')

          if (!normalizedId.includes('/node_modules/')) {
            return
          }

          if (normalizedId.includes('/node_modules/zrender/')) {
            return 'vendor-zrender'
          }

          if (normalizedId.includes('/node_modules/echarts/')) {
            return 'vendor-echarts'
          }

          if (normalizedId.includes('/node_modules/@element-plus/icons-vue/')) {
            return 'vendor-icons'
          }

          if (
            normalizedId.includes('/node_modules/element-plus/')
            || normalizedId.includes('/node_modules/@element-plus/')
            || normalizedId.includes('/node_modules/@ctrl/tinycolor/')
            || normalizedId.includes('/node_modules/async-validator/')
            || normalizedId.includes('/node_modules/dayjs/')
          ) {
            return 'vendor-element-plus'
          }

          if (
            normalizedId.includes('/node_modules/vue/')
            || normalizedId.includes('/node_modules/@vue/')
            || normalizedId.includes('/node_modules/vue-router/')
            || normalizedId.includes('/node_modules/pinia/')
          ) {
            return 'vendor-vue'
          }

          if (normalizedId.includes('/node_modules/axios/')) {
            return 'vendor-axios'
          }

          return 'vendor-misc'
        },
      },
    },
  },
  server: {
    port: 3000,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, ''),
      },
    },
  },
})
