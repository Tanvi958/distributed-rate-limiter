import { getApiBaseUrl } from '../api/rateLimiterApi';

export function Hero() {
  const apiBase = getApiBaseUrl();
  const originLabel =
    apiBase || (typeof window !== 'undefined' ? window.location.origin : '');

  return (
    <section id="home" className="hero">
      <div className="container hero-grid">
        <div className="hero-content">
          <div className="hero-eyebrow">Spring Boot 3 · Redis 7 · Atomic Lua Scripts</div>
          <h1>Distributed Rate Limiter</h1>
          <p className="hero-subtitle">A scalable rate limiting service powered by Redis.</p>
          <p className="hero-description">
            Incoming requests are evaluated against shared per-tenant quotas stored in Redis. Atomic Lua
            scripts execute read, check, and write operations in a single Redis round-trip using Redis
            server time, returning explicit <code>X-RateLimit-*</code> and <code>Retry-After</code>{' '}
            headers to callers.
          </p>
          <div className="hero-meta">
            <span className="meta-item">
              API Origin:{' '}
              <code>{originLabel || 'Same-origin'}</code>
            </span>
          </div>
        </div>

        <div className="hero-visual" aria-hidden="true">
          <div className="shield-card">
            <svg width="64" height="64" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.5">
              <path d="M12 2L4 5.5v6.2c0 5.1 3.4 9.7 8 11.3 4.6-1.6 8-6.2 8-11.3V5.5L12 2z" />
              <path d="M9 12l2 2 4-4" />
            </svg>
            <div className="shield-caption">
              <span className="shield-label">Atomic Quota Enforcement</span>
              <span className="shield-sub">200 Allow · 429 Throttle · 503 Fail-Closed</span>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
