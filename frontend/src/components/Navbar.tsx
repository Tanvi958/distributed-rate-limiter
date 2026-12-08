import { BackendHealthResult } from '../types/rateLimiter';

interface NavbarProps {
  health: BackendHealthResult;
  onRefreshHealth: () => void;
}

export function Navbar({ health, onRefreshHealth }: NavbarProps) {
  const statusLabel =
    health.state === 'connected'
      ? `Connected${health.latencyMs !== null ? ` (${health.latencyMs} ms)` : ''}`
      : health.state === 'checking'
        ? 'Checking backend...'
        : 'Backend unreachable';

  return (
    <header className="navbar">
      <div className="container navbar-inner">
        <a href="#home" className="brand">
          <span className="brand-icon" aria-hidden="true">
            <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M12 2L4 5.5v6.2c0 5.1 3.4 9.7 8 11.3 4.6-1.6 8-6.2 8-11.3V5.5L12 2z" />
              <path d="M9 12l2 2 4-4" />
            </svg>
          </span>
          <span className="brand-text">Distributed Rate Limiter</span>
        </a>

        <nav className="nav-links" aria-label="Primary navigation">
          <a href="#home">Home</a>
          <a href="#about">About</a>
          <a href="#api-docs">API Documentation</a>
        </nav>

        <div className="nav-status">
          <span
            className={`status-pill status-pill--${health.state}`}
            title={health.errorMessage ?? health.payload ?? 'Backend health status'}
          >
            <span className="status-dot" aria-hidden="true" />
            <span>{statusLabel}</span>
          </span>
          <button
            type="button"
            className="btn-icon"
            onClick={onRefreshHealth}
            disabled={health.state === 'checking'}
            title="Check /actuator/health"
            aria-label="Refresh backend connection status"
          >
            <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M21 12a9 9 0 1 1-2.64-6.36" />
              <polyline points="21 3 21 9 15 9" />
            </svg>
          </button>
        </div>
      </div>
    </header>
  );
}
