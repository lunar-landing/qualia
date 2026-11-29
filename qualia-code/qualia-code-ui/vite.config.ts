import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// qualia-code 前端工程（与 qualia-code 后端模块平级）：
//   dev   —— Vite dev server，/api 代理到本机 Spring Boot（CLI 默认 9090，可用 QUALIA_BACKEND 覆盖）
//   build —— 产物出到本目录 dist/，由 pom.xml 的 resources 映射打进 jar 的 static/（相对路径 base 兼容桌面版 WebView）
// 手工构建只需 npm run build；完整构建走根目录 mvn clean package（frontend-maven-plugin 自动跑 npm）
export default defineConfig({
  base: './',
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5273,
    proxy: {
      '/api': {
        target: process.env.QUALIA_BACKEND || 'http://localhost:9090',
        changeOrigin: true,
      },
    },
  },
})
