let csrfToken: string | null = null;

export function setCsrfToken(token: string | null) {
  csrfToken = token;
}

export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

export async function apiRequest<T>(path: string, options: RequestInit = {}): Promise<T> {
  const method = (options.method || 'GET').toUpperCase();
  const headers = new Headers(options.headers || {});

  if (options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  if (['POST', 'PUT', 'PATCH', 'DELETE'].includes(method) && csrfToken) {
    headers.set('X-CSRF-Token', csrfToken);
  }

  const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '';

  const response = await fetch(`${API_BASE_URL}${path}`,  {
    ...options,
    method,
    headers,
    credentials: 'include',
  });

  const headerCsrf = response.headers.get('X-CSRF-Token');
  if (headerCsrf) {
    csrfToken = headerCsrf;
  }

  const json = await response.json().catch(() => null);
  if (!response.ok || !json || json.success === false) {
    const msg = json?.error || `Request failed (${response.status})`;
    throw new ApiError(response.status, msg);
  }

  if (json.data && typeof json.data === 'object' && 'csrfToken' in json.data && json.data.csrfToken) {
    csrfToken = json.data.csrfToken;
  }

  return json.data as T;
}
