# Distributed Rate Limiter — Frontend Dashboard

React + Vite TypeScript dashboard for testing and inspecting the deployed Spring Boot + Redis rate limiter service (`https://distributed-rate-limiter-9ia9.onrender.com`).

## Local Development

```bash
cd frontend
npm install
npm run dev
```

Vite proxies `/api/*` to `https://distributed-rate-limiter-9ia9.onrender.com` (override with `VITE_DEV_PROXY_TARGET=http://localhost:8081` in `.env.local` to test against a local Docker/IDE backend).

## Production Build

```bash
cd frontend
npm run build
```

## Deploying on Render (Static Site)

The repository root includes [`render.yaml`](../render.yaml) configured as a Render Static Site (`distributed-rate-limiter-ui`) with rewrite rules:

1. `/api/*` -> `https://distributed-rate-limiter-9ia9.onrender.com/*` (same-origin server-side proxy so browser requests avoid cross-origin CORS restrictions and retain `X-RateLimit-*` / `Retry-After` headers without modifying the backend).
2. `/*` -> `/index.html` (SPA fallback).
