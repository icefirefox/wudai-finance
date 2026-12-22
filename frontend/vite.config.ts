import react from '@vitejs/plugin-react';
import { defineConfig, type Plugin } from 'vite';

/** 开发时让 /admin/ 下的页面地址都返回后台的 index.html，与 AdminPageController 一致。 */
const adminFallback: Plugin = {
  name: 'admin-fallback',
  configureServer(server) {
    server.middlewares.use((req, _res, next) => {
      if (/^\/admin(\/[^.]*)?$/.test(req.url?.split('?')[0] ?? '')) req.url = '/admin/index.html';
      next();
    });
  },
};

export default defineConfig({
  plugins: [react(), adminFallback],
  build: {
    // 输出到后端的类路径，由 Spring Boot 提供
    outDir: '../backend/target/classes/static',
    emptyOutDir: true,
    chunkSizeWarningLimit: 1500,
    rollupOptions: { input: { site: 'index.html', admin: 'admin/index.html' } },
  },
  server: { port: 5173, proxy: { '/api': 'http://localhost:8080' } },
});
