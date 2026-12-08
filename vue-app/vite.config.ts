import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

// https://vite.dev/config/
export default defineConfig(({ mode }) => ({
  plugins: [vue()],
  base: mode === 'development' ? '/static/' : './',
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:5000',
        changeOrigin: true
      },
      '/files': {
        target: 'http://localhost:5000',
        changeOrigin: true
      }
    }
  },
  build: {
    // 调整 chunk 大小警告限制（Element Plus 本身就很大，这是正常的）
    chunkSizeWarningLimit: 1500,
    rollupOptions: {
      output: {
        // 手动分割代码块
        manualChunks: (id) => {
          // Vue 核心库
          if (id.includes('node_modules/vue/') || 
              id.includes('node_modules/vue-router/') || 
              id.includes('node_modules/pinia/')) {
            return 'vue-vendor'
          }
          // Element Plus UI 库（包括图标）
          if (id.includes('node_modules/element-plus/') || 
              id.includes('node_modules/@element-plus/')) {
            return 'element-plus'
          }
          // Vue Flow 流程图库
          if (id.includes('node_modules/@vue-flow/')) {
            return 'vue-flow'
          }
          // 工具库
          if (id.includes('node_modules/axios/') || 
              id.includes('node_modules/lodash-es/')) {
            return 'utils'
          }
          // VueUse
          if (id.includes('node_modules/@vueuse/')) {
            return 'vueuse'
          }
        }
      }
    }
  }
}))
