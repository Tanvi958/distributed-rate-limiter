export function ArchitectureSection() {
  return (
    <section id="about" className="section">
      <div className="container">
        <div className="section-heading">
          <h2>How It Works</h2>
          <p>
            A stateless Spring Boot service delegates quota tracking to Redis so multiple backend or
            client application instances enforce one shared limit.
          </p>
        </div>

        <div className="feature-grid">
          <article className="feature-card">
            <div className="feature-icon" aria-hidden="true">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8">
                <rect x="2" y="3" width="8" height="6" rx="1" />
                <rect x="14" y="3" width="8" height="6" rx="1" />
                <rect x="8" y="15" width="8" height="6" rx="1" />
                <path d="M6 9v3h12V9M12 12v3" />
              </svg>
            </div>
            <h3>Distributed Architecture</h3>
            <p>
              Application instances call the central <code>/v1/check/{'{tenant}'}/{'{key}'}</code>{' '}
              endpoint directly or via the Spring Boot starter&apos;s <code>@RateLimit</code>{' '}
              annotation. Quotas are keyed by tenant and caller ID so separate instances share one
              limit.
            </p>
          </article>

          <article className="feature-card">
            <div className="feature-icon" aria-hidden="true">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8">
                <ellipse cx="12" cy="5" rx="8" ry="3" />
                <path d="M4 5v6c0 1.66 3.58 3 8 3s8-1.34 8-3V5" />
                <path d="M4 11v6c0 1.66 3.58 3 8 3s8-1.34 8-3v-6" />
              </svg>
            </div>
            <h3>Redis-based Rate Limiting</h3>
            <p>
              Supports Fixed Window, Token Bucket, Sliding Window Log (sorted set), and Sliding
              Window Counter. Time-based scripts read Redis <code>TIME</code> directly to stay
              immune to application host clock skew.
            </p>
          </article>

          <article className="feature-card">
            <div className="feature-icon" aria-hidden="true">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8">
                <path d="M13 2L3 14h9l-1 8 10-12h-9l1-8z" />
              </svg>
            </div>
            <h3>Concurrent Request Handling</h3>
            <p>
              Each decision runs inside an atomic Redis Lua script on Redis&apos;s single execution
              thread, preventing read-check-write race conditions under bursts while enforcing
              per-tenant fail-open or fail-closed timeouts.
            </p>
          </article>
        </div>
      </div>
    </section>
  );
}
