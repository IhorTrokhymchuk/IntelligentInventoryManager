import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ApiError, tokenStorage } from '../api/client';

interface ApiState<T> {
  data: T | null;
  error: string | null;
  loading: boolean;
}

export function useApi<T>(loader: () => Promise<T>, deps: unknown[]): ApiState<T> {
  const navigate = useNavigate();
  const [state, setState] = useState<ApiState<T>>({ data: null, error: null, loading: true });

  useEffect(() => {
    let active = true;
    setState((previous) => ({ ...previous, loading: true, error: null }));
    loader()
      .then((data) => {
        if (active) {
          setState({ data, error: null, loading: false });
        }
      })
      .catch((error: unknown) => {
        if (!active) {
          return;
        }
        if (error instanceof ApiError && error.status === 401) {
          tokenStorage.clear();
          navigate('/login', { replace: true });
          return;
        }
        const message = error instanceof Error ? error.message : 'Невідома помилка';
        setState({ data: null, error: message, loading: false });
      });
    return () => {
      active = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);

  return state;
}
