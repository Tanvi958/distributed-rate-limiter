export function ApiDocsSection() {
  return (
    <section id="api-docs" className="section section--bordered">
      <div className="container">
        <div className="section-heading">
          <h2>API Documentation</h2>
          <p>
            Exact endpoints, tenant policies, and response headers exposed by{' '}
            <code>ratelimiter-service</code>.
          </p>
        </div>

        <div className="docs-grid">
          <div className="card">
            <h3>Configured Tenants (<code>GET /v1/check/{'{tenant}'}/{'{key}'}</code>)</h3>
            <div className="table-scroll">
              <table className="docs-table">
                <thead>
                  <tr>
                    <th>Tenant</th>
                    <th>Algorithm</th>
                    <th>Limit</th>
                    <th>Window</th>
                    <th>Redis Down</th>
                  </tr>
                </thead>
                <tbody>
                  <tr>
                    <td><code>free</code></td>
                    <td><code>sliding-window-counter</code></td>
                    <td>10</td>
                    <td>60s</td>
                    <td>Fail-open (200)</td>
                  </tr>
                  <tr>
                    <td><code>pro</code></td>
                    <td><code>token-bucket</code></td>
                    <td>100</td>
                    <td>60s</td>
                    <td>Fail-open (200)</td>
                  </tr>
                  <tr>
                    <td><code>login</code></td>
                    <td><code>sliding-window-log</code></td>
                    <td>5</td>
                    <td>60s</td>
                    <td>Fail-closed (503)</td>
                  </tr>
                </tbody>
              </table>
            </div>

            <h3 className="docs-subheading">Response Headers</h3>
            <ul className="docs-list">
              <li>
                <code>X-RateLimit-Limit</code> — Configured limit for the tenant.
              </li>
              <li>
                <code>X-RateLimit-Remaining</code> — Remaining quota in the current window/bucket.
              </li>
              <li>
                <code>Retry-After</code> — Whole seconds until the next request can succeed (on 429).
              </li>
              <li>
                <code>X-RateLimit-Degraded</code> — Set to <code>fail-open</code> or{' '}
                <code>fail-closed</code> if Redis is unavailable.
              </li>
            </ul>
          </div>

          <div className="card">
            <h3>JSON Payload (<code>/v1/check/{'{tenant}'}/{'{key}'}</code>)</h3>
            <pre className="code-block">
              <code>{`HTTP/1.1 200 OK
X-RateLimit-Limit: 5
X-RateLimit-Remaining: 4
Content-Type: application/json

{
  "tenant": "login",
  "key": "user1",
  "allowed": true,
  "algorithm": "sliding-window-log",
  "limit": 5,
  "remaining": 4
}`}</code>
            </pre>

            <h3 className="docs-subheading">Additional Endpoints</h3>
            <ul className="docs-list">
              <li>
                <code>GET /actuator/health</code> — Service health check (<code>{`{"status":"UP"}`}</code>).
              </li>
              <li>
                <code>GET /fixed-lua/{'{clientId}'}</code>, <code>/token-bucket/{'{clientId}'}</code>,{' '}
                <code>/sliding-log/{'{clientId}'}</code>, <code>/sliding-counter/{'{clientId}'}</code>,{' '}
                <code>/naive/{'{clientId}'}</code> — Standalone algorithm demo endpoints (limit 5).
              </li>
              <li>
                <code>GET /safe/token-bucket/{'{clientId}'}</code> — Resilient token-bucket endpoint with{' '}
                <code>X-RateLimit-Degraded</code> header support.
              </li>
            </ul>
          </div>
        </div>
      </div>
    </section>
  );
}
