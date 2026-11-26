import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { api } from '../api/client';
import { forecast } from '../test/fixtures';
import ProductPage, { explanation, toChartData } from './ProductPage';

vi.mock('../api/client', async (importOriginal) => {
  const original = await importOriginal<typeof import('../api/client')>();
  return { ...original, api: { ...original.api, getForecast: vi.fn() } };
});

describe('ProductPage', () => {
  it('shows forecast details and explanation of the selected model', async () => {
    vi.mocked(api.getForecast).mockResolvedValue(forecast);
    render(
      <MemoryRouter initialEntries={['/products/2']}>
        <Routes>
          <Route path="/products/:productId" element={<ProductPage />} />
        </Routes>
      </MemoryRouter>,
    );

    expect(await screen.findByRole('heading', { name: 'Датчик ABS DEMO-0020' })).toBeInTheDocument();
    expect(screen.getByText(/Серед 16 моделей-кандидатів/)).toBeInTheDocument();
    expect(api.getForecast).toHaveBeenCalledWith(2);
  });

  it('builds chart data with forecast connected to the last actual month', () => {
    const data = toChartData(forecast);
    expect(data).toHaveLength(5);
    expect(data[2]).toEqual({ period: '10.2026', actual: 1, forecast: 0.6 });
    expect(data[3]).toEqual({ period: '11.2026', forecast: 0.6 });
  });

  it('explains fallback model when history is too short', () => {
    const text = explanation({ ...forecast, validationPeriods: 0 });
    expect(text).toContain('Історії недостатньо');
    expect(text).toContain('Переривчастий');
  });
});
