import { fileURLToPath, URL } from 'node:url'

import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    // 与 RUOYI--School 主前端(5173)错开，避免同仓库两个前端抢端口
    port: Number(process.env.WFIT_PORT ?? 5174),
    proxy: {
      // 若依标准开发代理前缀，转发至后端时去掉 /dev-api
      '/dev-api': {
        target: process.env.WFIT_API_TARGET ?? 'http://127.0.0.1:8081',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/dev-api/, ''),
      },
      // 本地降级存储的附件直链（app.storage.public-base）
      '/files': {
        target: process.env.WFIT_API_TARGET ?? 'http://127.0.0.1:8081',
        changeOrigin: true,
      },
    },
  },
})
