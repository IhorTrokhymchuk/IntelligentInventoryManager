import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { api } from '../api/client';
import { recommendations } from '../test/fixtures';
import RecommendationsPage from './RecommendationsPage';

vi.mock('../api/client', async (importOriginal) => {
  const original = await importOriginal<typeof import('../api/client')>();
  return { ...original, api: { ...original.api, getRecommendations: vi.fn() } };
});

function renderPage() {
  render(
    <MemoryRouter>
      <Routes>
        <Route path="/" element={<RecommendationsPage />} />
        <Route path="/products/:productId" element={<div>Картка товару</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('RecommendationsPage', () => {
  it('shows summary and recommendations', async () => {
    vi.mocked(api.getRecommendations).mockResolvedValue(recommendations);
    renderPage();

    const row = (await screen.findByText('Фільтр масляний DEMO-0001')).closest('tr')!;
    expect(within(row).getByText('Регулярний')).toBeInTheDocument();
    expect(within(row).getByText('16')).toBeInTheDocument();
    expect(screen.getByText('Потребують замовлення')).toBeInTheDocument();
    expect(screen.getByText('95 %')).toBeInTheDocument();
  });

  it('requests only products to reorder when filter is on', async () => {
    vi.mocked(api.getRecommendations).mockResolvedValue(recommendations);
    renderPage();
    await screen.findByText('Фільтр масляний DEMO-0001');

    await userEvent.click(screen.getByLabelText('Лише ті, що треба замовити'));

    expect(api.getRecommendations).toHaveBeenLastCalledWith(true);
  });

  it('filters rows by search text', async () => {
    vi.mocked(api.getRecommendations).mockResolvedValue(recommendations);
    renderPage();
    await screen.findByText('Фільтр масляний DEMO-0001');

    await userEvent.type(screen.getByPlaceholderText('Пошук за назвою або кодом'), 'ABS');

    expect(screen.queryByText('Фільтр масляний DEMO-0001')).not.toBeInTheDocument();
    expect(screen.getByText('Датчик ABS DEMO-0020')).toBeInTheDocument();
  });

  it('opens product card on row click', async () => {
    vi.mocked(api.getRecommendations).mockResolvedValue(recommendations);
    renderPage();

    await userEvent.click(await screen.findByText('Датчик ABS DEMO-0020'));

    expect(await screen.findByText('Картка товару')).toBeInTheDocument();
  });
});
