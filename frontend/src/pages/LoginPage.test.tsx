import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { api } from '../api/client';
import LoginPage from './LoginPage';

vi.mock('../api/client', async (importOriginal) => {
  const original = await importOriginal<typeof import('../api/client')>();
  return { ...original, api: { ...original.api, login: vi.fn() } };
});

function renderLogin() {
  render(
    <MemoryRouter initialEntries={['/login']}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<div>Головна сторінка</div>} />
      </Routes>
    </MemoryRouter>,
  );
}

describe('LoginPage', () => {
  it('redirects to recommendations after successful login', async () => {
    vi.mocked(api.login).mockResolvedValue('token');
    renderLogin();

    await userEvent.type(screen.getByLabelText('Email'), 'admin@i.com');
    await userEvent.type(screen.getByLabelText('Пароль'), 'password1');
    await userEvent.click(screen.getByRole('button', { name: 'Увійти' }));

    expect(await screen.findByText('Головна сторінка')).toBeInTheDocument();
    expect(api.login).toHaveBeenCalledWith('admin@i.com', 'password1');
  });

  it('shows error for wrong credentials', async () => {
    vi.mocked(api.login).mockRejectedValue(new Error('401'));
    renderLogin();

    await userEvent.type(screen.getByLabelText('Email'), 'admin@i.com');
    await userEvent.type(screen.getByLabelText('Пароль'), 'wrong');
    await userEvent.click(screen.getByRole('button', { name: 'Увійти' }));

    expect(await screen.findByText('Невірний email або пароль')).toBeInTheDocument();
  });
});
