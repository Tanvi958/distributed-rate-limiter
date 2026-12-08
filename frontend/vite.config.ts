import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const proxyTarget = env.VITE_DEV_PROXY_TARGET || 'https://distributed-rate-limiter-9ia9.onrender.com';

  const backendRoutes = [
    '/v1',
    '/actuator',
    '/fixed-lua',
    '/token-bucket',
    '/sliding-log',
    '/sliding-counter',
    '/naive',
    '/safe',
    '/skew',
    '/redis-time',
  ];

  const proxy = Object.fromEntries(
    backendRoutes.map((route) => [
      route,
      {
        target: proxyTarget,
        changeOrigin: true,
      },
    ]),
  );

  return {
    plugins: [react()],
    server: {
      port: 5173,
      proxy,
    },
  };
});
