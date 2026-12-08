import { useState } from 'react';
import { RequestExecutionResult } from '../types/rateLimiter';

interface ResponseInspectorProps {
  latestResult: RequestExecutionResult | null;
  history: RequestExecutionResult[];
}

export function ResponseInspector({ latestResult, history }: ResponseInspectorProps) {
  const [copied, setCopied] = useState(false);

  const formattedPayload = latestResult
    ? latestResult.jsonBody
      ? JSON.stringify(latestResult.jsonBody, null, 2)
      : latestResult.rawBody || latestResult.networkError || '(empty response)'
    : '';

  async function handleCopy() {
    if (!formattedPayload) {
      return;
    }
    try {
      await navigator.clipboard.writeText(formattedPayload);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  }

  return (
    <section className="card" aria-labelledby="inspector-title">
      <div className="card-header">
        <div>
          <h2 id="inspector-title">Response Inspector</h2>
          <p className="card-subtitle">
            Inspect actual HTTP status codes, rate-limit headers, and raw response payloads.
          </p>
        </div>

        {latestResult && (
          <button
            type="button"
            className="btn-secondary btn-sm"
            onClick={handleCopy}
          >
            {copied ? 'Copied' : latestResult.jsonBody ? 'Copy JSON' : 'Copy Body'}
          </button>
        )}
      </div>

      {!latestResult ? (
        <div className="empty-state">
          Click <strong>Send Request</strong> above to call the live backend and inspect the response.
        </div>
      ) : (
        <div className="inspector-body">
          <StatusBanner result={latestResult} />

          <div className="headers-strip">
            <div className="header-chip">
              <span className="header-key">Status</span>
              <code>
                {latestResult.networkError
                  ? 'ERR'
                  : `${latestResult.httpStatus} ${latestResult.statusText}`}
              </code>
            </div>
            <div className="header-chip">
              <span className="header-key">Latency</span>
              <code>{latestResult.durationMs} ms</code>
            </div>
            <div className="header-chip">
              <span className="header-key">X-RateLimit-Limit</span>
              <code>{latestResult.headers.limit ?? '—'}</code>
            </div>
            <div className="header-chip">
              <span className="header-key">X-RateLimit-Remaining</span>
              <code>{latestResult.headers.remaining ?? '—'}</code>
            </div>
            <div className="header-chip">
              <span className="header-key">Retry-After</span>
              <code>
                {latestResult.headers.retryAfterSeconds !== null
                  ? `${latestResult.headers.retryAfterSeconds}s`
                  : '—'}
              </code>
            </div>
            {latestResult.headers.degraded && (
              <div className="header-chip header-chip--warn">
                <span className="header-key">X-RateLimit-Degraded</span>
                <code>{latestResult.headers.degraded}</code>
              </div>
            )}
          </div>

          <div className="code-block-wrapper">
            <div className="code-block-header">
              <span>
                {latestResult.jsonBody ? 'Response JSON' : 'Response Body (Plain Text)'}
              </span>
              <code>{latestResult.requestPath}</code>
            </div>
            <pre className="code-block">
              <code>{formattedPayload}</code>
            </pre>
          </div>
        </div>
      )}

      {history.length > 0 && (
        <div className="history-section">
          <h3>Recent Session Requests</h3>
          <div className="table-scroll">
            <table className="history-table">
              <thead>
                <tr>
                  <th>Time</th>
                  <th>Path</th>
                  <th>Status</th>
                  <th>Remaining</th>
                  <th>Retry-After</th>
                  <th>Latency</th>
                </tr>
              </thead>
              <tbody>
                {history.map((item) => (
                  <tr key={item.id}>
                    <td>{item.timestamp}</td>
                    <td>
                      <code>{item.requestPath}</code>
                    </td>
                    <td>
                      <span
                        className={`table-status table-status--${
                          item.httpStatus === 200
                            ? 'ok'
                            : item.httpStatus === 429
                              ? 'limit'
                              : 'err'
                        }`}
                      >
                        {item.networkError ? 'ERR' : item.httpStatus}
                      </span>
                    </td>
                    <td>{item.headers.remaining ?? '—'}</td>
                    <td>
                      {item.headers.retryAfterSeconds !== null
                        ? `${item.headers.retryAfterSeconds}s`
                        : '—'}
                    </td>
                    <td>{item.durationMs} ms</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </section>
  );
}

function StatusBanner({ result }: { result: RequestExecutionResult }) {
  if (result.networkError) {
    return (
      <div className="decision-banner decision-banner--error">
        <div>
          <strong>Connection Error</strong>
          <p>{result.networkError}</p>
        </div>
      </div>
    );
  }

  if (result.httpStatus === 200) {
    return (
      <div className="decision-banner decision-banner--allowed">
        <div>
          <strong>HTTP 200 — Request Allowed</strong>
          <p>
            {result.headers.remaining !== null
              ? `${result.headers.remaining} request${result.headers.remaining === 1 ? '' : 's'} remaining in the current window.`
              : 'Request accepted by the backend rate limiter.'}
            {result.headers.degraded
              ? ` (Degraded mode: ${result.headers.degraded})`
              : ''}
          </p>
        </div>
      </div>
    );
  }

  if (result.httpStatus === 429) {
    return (
      <div className="decision-banner decision-banner--limited">
        <div>
          <strong>HTTP 429 — Too Many Requests</strong>
          <p>
            Configured limit exceeded.
            {result.headers.retryAfterSeconds !== null
              ? ` Retry after ${result.headers.retryAfterSeconds} second${result.headers.retryAfterSeconds === 1 ? '' : 's'}.`
              : ' Wait for the current window or bucket tokens to recover.'}
          </p>
        </div>
      </div>
    );
  }

  return (
    <div className="decision-banner decision-banner--error">
      <div>
        <strong>
          HTTP {result.httpStatus} — {result.statusText}
        </strong>
        <p>
          {result.headers.degraded === 'fail-closed'
            ? 'Backend Redis is unavailable and this tenant is configured to fail closed (503).'
            : result.jsonBody?.error ?? 'Unexpected response from the backend.'}
        </p>
      </div>
    </div>
  );
}
