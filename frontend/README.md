# Distributed Rate Limiter — Frontend Dashboard

React + Vite TypeScript dashboard integrated directly into `ratelimiter-service` so a single Spring Boot deployment serves both the UI (`/`) and the rate-limiter REST APIs (`/v1/check/...`, `/actuator/health`, etc.) on the same origin.

## Local Development

```bash
cd frontend
npm install
npm run dev
```

In development, Vite proxies backend routes (`/v1`, `/actuator`, `/fixed-lua`, `/token-bucket`, `/sliding-log`, `/sliding-counter`, `/naive`, `/safe`, `/skew`, `/redis-time`) to `VITE_DEV_PROXY_TARGET` (default `https://distributed-rate-limiter-9ia9.onrender.com`; set `VITE_DEV_PROXY_TARGET=http://localhost:8081` in `.env.local` to target a local backend).

## Production Build & Single-Service Deployment

The multi-stage [`ratelimiter-service/Dockerfile`](../ratelimiter-service/Dockerfile) builds `frontend/dist` with Node 22, copies the output into `ratelimiter-service/src/main/resources/static/`, and packages everything into the Spring Boot executable JAR.
