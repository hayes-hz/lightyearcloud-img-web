import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'

// 光年云图前端构建配置
// - 开发：npm run dev（默认 5173，/api 与 /files 代理到后端 8080）
// - 生产：npm run build 直接产出到后端静态目录，实现「一个 jar = 前后端一体」
//   可通过 BACKEND_STATIC 环境变量改产物目录，或 npm run build -- --outDir dist 单独发布
export default defineConfig({
  plugins: [vue(), tailwindcss()],
  build: {
    outDir: process.env.BACKEND_STATIC || '../server/src/main/resources/static',
    emptyOutDir: true
  },
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://127.0.0.1:8080', changeOrigin: true },
      '/files': { target: 'http://127.0.0.1:8080', changeOrigin: true }
    }
  }
})