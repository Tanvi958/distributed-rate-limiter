import { FormEvent } from 'react';
import { BACKEND_ENDPOINTS } from '../config/endpoints';
import { EndpointDefinition } from '../types/rateLimiter';

interface RequestTestingPanelProps {
  userId: string;
  onUserIdChange: (value: string) => void;
  selectedEndpoint: EndpointDefinition;
  onEndpointChange: (endpointId: string) => void;
  onSendRequest: () => void;
  onResetSessionStats: () => void;
  isLoading: boolean;
  isSlowResponse: boolean;
}

export function RequestTestingPanel({
  userId,
  onUserIdChange,
  selectedEndpoint,
  onEndpointChange,
  onSendRequest,
  onResetSessionStats,
  isLoading,
  isSlowResponse,
}: RequestTestingPanelProps) {
  const effectiveUserId = userId.trim() || 'user1';
  const resolvedPath = selectedEndpoint.buildPath(effectiveUserId);

  const tenantEndpoints = BACKEND_ENDPOINTS.filter((e) => e.group === 'tenant');
  const demoEndpoints = BACKEND_ENDPOINTS.filter((e) => e.group !== 'tenant');

  function handleSubmit(event: FormEvent) {
    event.preventDefault();
    onSendRequest();
  }

  return (
    <section className="card" aria-labelledby="testing-panel-title">
      <div className="card-header">
        <div>
          <h2 id="testing-panel-title">Request Testing Panel</h2>
          <p className="card-subtitle">
            Send live requests to the deployed backend and observe rate limiting in real time.
          </p>
        </div>
      </div>

      <form className="testing-form" onSubmit={handleSubmit}>
        <div className="form-grid">
          <div className="form-field">
            <label htmlFor="user-id-input">User / Client ID</label>
            <input
              id="user-id-input"
              type="text"
              value={userId}
              onChange={(e) => onUserIdChange(e.target.value)}
              placeholder="user1"
              autoComplete="off"
              spellCheck={false}
            />
            <span className="field-hint">
              Passed as the path key/clientId. Change ID to isolate counters per caller.
            </span>
          </div>

          <div className="form-field">
            <label htmlFor="endpoint-select">Backend Endpoint</label>
            <select
              id="endpoint-select"
              value={selectedEndpoint.id}
              onChange={(e) => onEndpointChange(e.target.value)}
            >
              <optgroup label="Per-Tenant API (Structured JSON + Headers)">
                {tenantEndpoints.map((ep) => (
                  <option key={ep.id} value={ep.id}>
                    {ep.label}
                  </option>
                ))}
              </optgroup>
              <optgroup label="Algorithm & Resilience Endpoints (Plain Text)">
                {demoEndpoints.map((ep) => (
                  <option key={ep.id} value={ep.id}>
                    {ep.label}
                  </option>
                ))}
              </optgroup>
            </select>
            <span className="field-hint">{selectedEndpoint.summary}</span>
          </div>
        </div>

        <div className="request-preview">
          <span className="method-badge">{selectedEndpoint.method}</span>
          <code className="request-path">{resolvedPath}</code>
        </div>

        <div className="form-actions">
          <button type="submit" className="btn-primary" disabled={isLoading}>
            {isLoading ? (
              <>
                <span className="spinner" aria-hidden="true" />
                Sending Request...
              </>
            ) : (
              'Send Request'
            )}
          </button>

          <button
            type="button"
            className="btn-secondary"
            onClick={onResetSessionStats}
            disabled={isLoading}
          >
            Clear Browser Session Stats
          </button>
        </div>

        {isSlowResponse && (
          <div className="notice notice--info" role="status">
            Waiting for backend response. Render free-tier services can take up to ~45 seconds on a
            cold start.
          </div>
        )}
      </form>
    </section>
  );
}
