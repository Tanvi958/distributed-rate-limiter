import {
  BackendHealthResult,
  CheckApiJsonBody,
  EndpointDefinition,
  RateLimitHeaders,
  RequestExecutionResult,
} from '../types/rateLimiter';

const REQUEST_TIMEOUT_MS = 45_000;
const HEALTH_TIMEOUT_MS = 45_000;

export function getApiBaseUrl(): string {
  const configured = import.meta.env.VITE_API_BASE_URL as string | undefined;
  if (configured && configured.trim().length > 0) {
    return configured.trim().replace(/\/+$/, '');
  }
  return '/api';
}

function parseOptionalInt(value: string | null): number | null {
  if (!value) {
    return null;
  }
  const parsed = Number.parseInt(value.trim(), 10);
  return Number.isFinite(parsed) ? parsed : null;
}

function extractHeaders(headers: Headers): RateLimitHeaders {
  return {
    limit: parseOptionalInt(headers.get('X-RateLimit-Limit')),
    remaining: parseOptionalInt(headers.get('X-RateLimit-Remaining')),
    retryAfterSeconds: parseOptionalInt(headers.get('Retry-After')),
    degraded: headers.get('X-RateLimit-Degraded'),
  };
}

function createId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

async function fetchWithTimeout(url: string, timeoutMs: number): Promise<Response> {
  const controller = new AbortController();
  const timer = window.setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, {
      method: 'GET',
      signal: controller.signal,
      headers: {
        Accept: 'application/json, text/plain, */*',
      },
    });
  } finally {
    window.clearTimeout(timer);
  }
}

export async function checkBackendHealth(): Promise<BackendHealthResult> {
  const baseUrl = getApiBaseUrl();
  const startedAt = performance.now();
  const checkedAt = new Date().toLocaleTimeString();

  try {
    const response = await fetchWithTimeout(`${baseUrl}/actuator/health`, HEALTH_TIMEOUT_MS);
    const latencyMs = Math.round(performance.now() - startedAt);
    const bodyText = await response.text();

    let isUp = response.ok;
    try {
      const parsed = JSON.parse(bodyText) as { status?: string };
      if (parsed.status) {
        isUp = response.ok && parsed.status.toUpperCase() === 'UP';
      }
    } catch {
      // Non-JSON response; rely on HTTP status
    }

    return {
      state: isUp ? 'connected' : 'unreachable',
      statusCode: response.status,
      latencyMs,
      payload: bodyText,
      errorMessage: isUp ? null : `Health endpoint returned HTTP ${response.status}`,
      checkedAt,
    };
  } catch (error) {
    const latencyMs = Math.round(performance.now() - startedAt);
    const message =
      error instanceof DOMException && error.name === 'AbortError'
        ? 'Health check timed out after 45s (Render instance may still be waking up).'
        : error instanceof Error
          ? error.message
          : 'Network error while reaching backend.';

    return {
      state: 'unreachable',
      statusCode: null,
      latencyMs,
      payload: null,
      errorMessage: message,
      checkedAt,
    };
  }
}

export async function sendRateLimitRequest(
  endpoint: EndpointDefinition,
  userId: string,
): Promise<RequestExecutionResult> {
  const baseUrl = getApiBaseUrl();
  const requestPath = endpoint.buildPath(userId);
  const fullUrl = `${baseUrl}${requestPath}`;
  const startedAt = performance.now();
  const timestamp = new Date().toLocaleTimeString();

  try {
    const response = await fetchWithTimeout(fullUrl, REQUEST_TIMEOUT_MS);
    const durationMs = Math.round(performance.now() - startedAt);
    const rawBody = await response.text();
    const headers = extractHeaders(response.headers);

    let jsonBody: CheckApiJsonBody | null = null;
    if (rawBody.trim().startsWith('{')) {
      try {
        jsonBody = JSON.parse(rawBody) as CheckApiJsonBody;
      } catch {
        jsonBody = null;
      }
    }

    const allowed =
      jsonBody && typeof jsonBody.allowed === 'boolean'
        ? jsonBody.allowed
        : response.status === 200
          ? true
          : response.status === 429 || response.status === 503
            ? false
            : null;

    return {
      id: createId(),
      timestamp,
      endpointId: endpoint.id,
      requestPath,
      httpStatus: response.status,
      statusText: response.statusText || defaultStatusText(response.status),
      durationMs,
      responseKind: jsonBody ? 'json' : endpoint.responseKind,
      rawBody,
      jsonBody,
      headers: {
        limit: headers.limit ?? jsonBody?.limit ?? null,
        remaining: headers.remaining ?? jsonBody?.remaining ?? null,
        retryAfterSeconds: headers.retryAfterSeconds,
        degraded: headers.degraded,
      },
      allowed,
      networkError: null,
    };
  } catch (error) {
    const durationMs = Math.round(performance.now() - startedAt);
    const message =
      error instanceof DOMException && error.name === 'AbortError'
        ? 'Request timed out after 45s. Render free-tier services can take up to ~45s to wake from sleep.'
        : error instanceof Error
          ? error.message
          : 'Network request failed.';

    return {
      id: createId(),
      timestamp,
      endpointId: endpoint.id,
      requestPath,
      httpStatus: 0,
      statusText: 'Network Error',
      durationMs,
      responseKind: endpoint.responseKind,
      rawBody: '',
      jsonBody: null,
      headers: {
        limit: null,
        remaining: null,
        retryAfterSeconds: null,
        degraded: null,
      },
      allowed: null,
      networkError: message,
    };
  }
}

function defaultStatusText(status: number): string {
  switch (status) {
    case 200:
      return 'OK';
    case 404:
      return 'Not Found';
    case 429:
      return 'Too Many Requests';
    case 503:
      return 'Service Unavailable';
    default:
      return 'Response';
  }
}
