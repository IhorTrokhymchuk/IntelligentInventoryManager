import type { EvaluationReport, ProductForecast, ReplenishmentResponse } from './types';

const TOKEN_KEY = 'inventory-manager-token';
const API_PREFIX = '/api';

export class ApiError extends Error {
  constructor(
    public readonly status: number,
    message: string,
  ) {
    super(message);
  }
}

export const tokenStorage = {
  get(): string | null {
    try {
      return window.localStorage.getItem(TOKEN_KEY);
    } catch {
      return null;
    }
  },
  set(token: string): void {
    try {
      window.localStorage.setItem(TOKEN_KEY, token);
    } catch {
      // storage unavailable: token lives only for this page
    }
  },
  clear(): void {
    try {
      window.localStorage.removeItem(TOKEN_KEY);
    } catch {
      // ignore
    }
  },
};

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  headers.set('Content-Type', 'application/json');
  const token = tokenStorage.get();
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  const response = await fetch(`${API_PREFIX}${path}`, { ...init, headers });
  if (!response.ok) {
    let message = `Помилка ${response.status}`;
    try {
      const body = await response.json();
      if (body && typeof body.error === 'string') {
        message = body.error;
      } else if (body && Array.isArray(body.errors)) {
        message = body.errors.join(', ');
      }
    } catch {
      // response without JSON body
    }
    throw new ApiError(response.status, message);
  }
  return (await response.json()) as T;
}

export const api = {
  async login(email: string, password: string): Promise<string> {
    const result = await request<{ token: string }>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    tokenStorage.set(result.token);
    return result.token;
  },
  getRecommendations(onlyReorderNeeded = false): Promise<ReplenishmentResponse> {
    return request(`/replenishment/recommendations?onlyReorderNeeded=${onlyReorderNeeded}`);
  },
  getForecast(productId: number): Promise<ProductForecast> {
    return request(`/forecast/${productId}`);
  },
  getAccuracy(): Promise<EvaluationReport> {
    return request('/analytics/forecast-accuracy');
  },
};
