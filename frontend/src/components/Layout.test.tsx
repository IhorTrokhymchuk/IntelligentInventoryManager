import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { ApiError, api, tokenStorage } from '../api/client';
import RecommendationsPage from '../pages/RecommendationsPage';
import Layout from './Layout';

vi.mock('../api/client', async (importOriginal) => {
  const original = await importOriginal<typeof import('../api/client')>();
  return { ...original, api: { ...original.api, getRecommendations: vi.fn() } };
});

function renderApp() {
  render(
    <MemoryRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route path="/" element={<RecommendationsPage />} />
        </Route>
        <Route path="/login" element={<div>Сторінка входу</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('Layout and session handling', () => {
  it('logout clears token and opens login page', async () => {
    tokenStorage.set('token');
    vi.mocked(api.getRecommendations).mockReturnValue(new Promise(() => {}));
    renderApp();

    await userEvent.click(screen.getByRole('button', { name: 'Вийти' }));

    expect(screen.getByText('Сторінка входу')).toBeInTheDocument();
    expect(tokenStorage.get()).toBeNull();
  });

  it('expired session (401) redirects to login', async () => {
    tokenStorage.set('expired');
    vi.mocked(api.getRecommendations).mockRejectedValue(new ApiError(401, 'Unauthorized'));
    renderApp();

    expect(await screen.findByText('Сторінка входу')).toBeInTheDocument();
    expect(tokenStorage.get()).toBeNull();
  });

  it('server error is shown to the user', async () => {
    vi.mocked(api.getRecommendations).mockRejectedValue(new ApiError(500, 'Помилка 500'));
    renderApp();

    expect(await screen.findByText('Помилка 500')).toBeInTheDocument();
  });
});
