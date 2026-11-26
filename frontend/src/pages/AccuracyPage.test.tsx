import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { api } from '../api/client';
import { accuracy } from '../test/fixtures';
import AccuracyPage from './AccuracyPage';

vi.mock('../api/client', async (importOriginal) => {
  const original = await importOriginal<typeof import('../api/client')>();
  return { ...original, api: { ...original.api, getAccuracy: vi.fn() } };
});

describe('AccuracyPage', () => {
  it('shows overall and per-class scores', async () => {
    vi.mocked(api.getAccuracy).mockResolvedValue(accuracy);
    render(
      <MemoryRouter>
        <AccuracyPage />
      </MemoryRouter>,
    );

    expect(await screen.findByText('28 з 50')).toBeInTheDocument();
    expect(screen.getAllByText('Адаптивний вибір моделі')).toHaveLength(2);
    expect(screen.getByText('Регулярний')).toBeInTheDocument();
  });
});
