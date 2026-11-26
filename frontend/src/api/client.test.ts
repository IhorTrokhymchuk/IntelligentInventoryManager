import { afterEach, describe, expect, it, vi } from 'vitest';
import { api, ApiError, tokenStorage } from './client';

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('api client', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('stores token after login', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(200, { token: 'abc' }));
    vi.stubGlobal('fetch', fetchMock);

    await api.login('admin@i.com', 'secret');

    expect(tokenStorage.get()).toBe('abc');
    expect(fetchMock).toHaveBeenCalledWith('/api/auth/login', expect.objectContaining({ method: 'POST' }));
  });

  it('sends bearer token with requests', async () => {
    tokenStorage.set('token-1');
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse(200, {}));
    vi.stubGlobal('fetch', fetchMock);

    await api.getForecast(7);

    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe('/api/forecast/7');
    expect((init.headers as Headers).get('Authorization')).toBe('Bearer token-1');
  });

  it('throws ApiError with status for failed responses', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse(404, { error: 'Not found' })));

    await expect(api.getForecast(1)).rejects.toEqual(new ApiError(404, 'Not found'));
    await expect(api.getForecast(1)).rejects.toMatchObject({ status: 404 });
  });
});
