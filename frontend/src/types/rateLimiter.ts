export type EndpointGroup = 'tenant' | 'algorithm' | 'resilience';

export type ResponseKind = 'json' | 'text';

export interface EndpointDefinition {
  id: string;
  label: string;
  group: EndpointGroup;
  method: 'GET';
  pathTemplate: string;
  buildPath: (userId: string) => string;
  algorithm: string;
  configuredLimit: number;
  windowLabel: string;
  failureMode: 'open' | 'closed' | 'none';
  responseKind: ResponseKind;
  summary: string;
}

export interface CheckApiJsonBody {
  tenant?: string;
  key?: string;
  allowed?: boolean;
  algorithm?: string;
  limit?: number;
  remaining?: number;
  error?: string;
}

export interface RateLimitHeaders {
  limit: number | null;
  remaining: number | null;
  retryAfterSeconds: number | null;
  degraded: string | null;
}

export interface RequestExecutionResult {
  id: string;
  timestamp: string;
  endpointId: string;
  requestPath: string;
  httpStatus: number;
  statusText: string;
  durationMs: number;
  responseKind: ResponseKind;
  rawBody: string;
  jsonBody: CheckApiJsonBody | null;
  headers: RateLimitHeaders;
  allowed: boolean | null;
  networkError: string | null;
}

export type BackendHealthState = 'checking' | 'connected' | 'unreachable';

export interface BackendHealthResult {
  state: BackendHealthState;
  statusCode: number | null;
  latencyMs: number | null;
  payload: string | null;
  errorMessage: string | null;
  checkedAt: string;
}

export interface SessionStats {
  totalRequests: number;
  allowedRequests: number;
  rateLimitedRequests: number;
  errorRequests: number;
}
