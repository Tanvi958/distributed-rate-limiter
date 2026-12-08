import { useCallback, useEffect, useState } from 'react';
import { checkBackendHealth, sendRateLimitRequest } from './api/rateLimiterApi';
import { ApiDocsSection } from './components/ApiDocsSection';
import { ArchitectureSection } from './components/ArchitectureSection';
import { Hero } from './components/Hero';
import { LiveStatsPanel } from './components/LiveStatsPanel';
import { Navbar } from './components/Navbar';
import { RequestTestingPanel } from './components/RequestTestingPanel';
import { ResponseInspector } from './components/ResponseInspector';
import { BACKEND_ENDPOINTS, DEFAULT_ENDPOINT_ID } from './config/endpoints';
import {
  BackendHealthResult,
  RequestExecutionResult,
  SessionStats,
} from './types/rateLimiter';

const INITIAL_HEALTH: BackendHealthResult = {
  state: 'checking',
  statusCode: null,
  latencyMs: null,
  payload: null,
  errorMessage: null,
  checkedAt: '',
};

const INITIAL_STATS: SessionStats = {
  totalRequests: 0,
  allowedRequests: 0,
  rateLimitedRequests: 0,
  errorRequests: 0,
};

export function App() {
  const [health, setHealth] = useState<BackendHealthResult>(INITIAL_HEALTH);
  const [userId, setUserId] = useState('user1');
  const [selectedEndpointId, setSelectedEndpointId] = useState(DEFAULT_ENDPOINT_ID);
  const [isLoading, setIsLoading] = useState(false);
  const [isSlowResponse, setIsSlowResponse] = useState(false);
  const [latestResult, setLatestResult] = useState<RequestExecutionResult | null>(null);
  const [history, setHistory] = useState<RequestExecutionResult[]>([]);
  const [sessionStats, setSessionStats] = useState<SessionStats>(INITIAL_STATS);

  const selectedEndpoint =
    BACKEND_ENDPOINTS.find((ep) => ep.id === selectedEndpointId) ?? BACKEND_ENDPOINTS[0];

  const refreshHealth = useCallback(async () => {
    setHealth((prev) => ({ ...prev, state: 'checking', errorMessage: null }));
    const result = await checkBackendHealth();
    setHealth(result);
  }, []);

  useEffect(() => {
    void refreshHealth();
  }, [refreshHealth]);

  async function handleSendRequest() {
    if (isLoading) {
      return;
    }

    const effectiveUserId = userId.trim() || 'user1';
    setIsLoading(true);
    setIsSlowResponse(false);

    const slowTimer = window.setTimeout(() => {
      setIsSlowResponse(true);
    }, 3000);

    try {
      const result = await sendRateLimitRequest(selectedEndpoint, effectiveUserId);
      setLatestResult(result);
      setHistory((prev) => [result, ...prev].slice(0, 8));
      setSessionStats((prev) => ({
        totalRequests: prev.totalRequests + 1,
        allowedRequests:
          prev.allowedRequests + (result.httpStatus === 200 ? 1 : 0),
        rateLimitedRequests:
          prev.rateLimitedRequests + (result.httpStatus === 429 ? 1 : 0),
        errorRequests:
          prev.errorRequests +
          (result.httpStatus !== 200 && result.httpStatus !== 429 ? 1 : 0),
      }));

      if (result.httpStatus > 0 && health.state !== 'connected') {
        setHealth((prev) => ({
          ...prev,
          state: 'connected',
          errorMessage: null,
        }));
      } else if (result.networkError) {
        setHealth((prev) => ({
          ...prev,
          state: 'unreachable',
          errorMessage: result.networkError,
        }));
      }
    } finally {
      window.clearTimeout(slowTimer);
      setIsLoading(false);
      setIsSlowResponse(false);
    }
  }

  function handleResetSessionStats() {
    setSessionStats(INITIAL_STATS);
    setHistory([]);
    setLatestResult(null);
  }

  return (
    <div className="app-shell">
      <Navbar health={health} onRefreshHealth={() => void refreshHealth()} />

      <main>
        <Hero />

        <div className="container dashboard-stack">
          <div className="dashboard-grid">
            <RequestTestingPanel
              userId={userId}
              onUserIdChange={setUserId}
              selectedEndpoint={selectedEndpoint}
              onEndpointChange={setSelectedEndpointId}
              onSendRequest={() => void handleSendRequest()}
              onResetSessionStats={handleResetSessionStats}
              isLoading={isLoading}
              isSlowResponse={isSlowResponse}
            />

            <LiveStatsPanel
              endpoint={selectedEndpoint}
              latestResult={latestResult}
              sessionStats={sessionStats}
            />
          </div>

          <ResponseInspector latestResult={latestResult} history={history} />
        </div>

        <ArchitectureSection />
        <ApiDocsSection />
      </main>

      <footer className="footer">
        <div className="container footer-inner">
          <span>Distributed Rate Limiter · Spring Boot 3.5 + Redis 7 + Lua</span>
          <span>Live stats only reflect responses from the connected backend and this browser session.</span>
        </div>
      </footer>
    </div>
  );
}

export default App;
