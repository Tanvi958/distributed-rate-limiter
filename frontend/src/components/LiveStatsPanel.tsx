import { EndpointDefinition, RequestExecutionResult, SessionStats } from '../types/rateLimiter';

interface LiveStatsPanelProps {
  endpoint: EndpointDefinition;
  latestResult: RequestExecutionResult | null;
  sessionStats: SessionStats;
}

export function LiveStatsPanel({
  endpoint,
  latestResult,
  sessionStats,
}: LiveStatsPanelProps) {
  const configuredLimit =
    latestResult?.headers.limit ?? endpoint.configuredLimit;

  const remainingDisplay = latestResult
    ? latestResult.headers.remaining !== null
      ? String(latestResult.headers.remaining)
      : endpoint.responseKind === 'text'
        ? 'N/A (text endpoint)'
        : '—'
    : '—';

  const currentStatusDisplay = latestResult
    ? latestResult.networkError
      ? 'Network Error'
      : `${latestResult.httpStatus} ${latestResult.statusText}`
    : 'No requests sent';

  const statusTone = !latestResult
    ? 'neutral'
    : latestResult.httpStatus === 200
      ? 'success'
      : latestResult.httpStatus === 429
        ? 'danger'
        : 'warning';

  const retryDisplay =
    latestResult?.headers.retryAfterSeconds !== null &&
    latestResult?.headers.retryAfterSeconds !== undefined
      ? `${latestResult.headers.retryAfterSeconds}s`
      : '—';

  return (
    <section className="card" aria-labelledby="stats-panel-title">
      <div className="card-header">
        <div>
          <h2 id="stats-panel-title">Live Statistics</h2>
          <p className="card-subtitle">
            Server configuration and real responses alongside local browser session totals.
          </p>
        </div>
      </div>

      <div className="stats-group">
        <div className="stats-group-label">Backend Endpoint & Latest Server Response</div>
        <div className="stats-grid">
          <div className="stat-tile">
            <span className="stat-label">Configured Limit</span>
            <span className="stat-value">{configuredLimit} req</span>
          </div>
          <div className="stat-tile">
            <span className="stat-label">Time Window</span>
            <span className="stat-value">{endpoint.windowLabel}</span>
          </div>
          <div className="stat-tile">
            <span className="stat-label">Current Request Status</span>
            <span className={`stat-value stat-value--${statusTone}`}>
              {currentStatusDisplay}
            </span>
          </div>
          <div className="stat-tile">
            <span className="stat-label">Remaining Requests</span>
            <span className="stat-value">{remainingDisplay}</span>
          </div>
          <div className="stat-tile">
            <span className="stat-label">Retry-After Header</span>
            <span className="stat-value">{retryDisplay}</span>
          </div>
          <div className="stat-tile">
            <span className="stat-label">Algorithm</span>
            <span className="stat-value stat-value--small">{endpoint.algorithm}</span>
          </div>
        </div>
      </div>

      <div className="stats-group stats-group--local">
        <div className="stats-group-header">
          <span className="stats-group-label">Browser Session Counters</span>
          <span className="local-badge">Tracked locally in browser</span>
        </div>
        <div className="stats-grid stats-grid--three">
          <div className="stat-tile">
            <span className="stat-label">Successful (HTTP 200)</span>
            <span className="stat-value stat-value--success">
              {sessionStats.allowedRequests}
            </span>
          </div>
          <div className="stat-tile">
            <span className="stat-label">Rate Limited (HTTP 429)</span>
            <span className="stat-value stat-value--danger">
              {sessionStats.rateLimitedRequests}
            </span>
          </div>
          <div className="stat-tile">
            <span className="stat-label">Total Sent</span>
            <span className="stat-value">{sessionStats.totalRequests}</span>
          </div>
        </div>
      </div>
    </section>
  );
}
