import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { AdjusterProvider } from '../context/AdjusterContext';

/** Renders `element` at `route` (matched by `path`) with a fresh QueryClient (no retries, no cache sharing). */
export function renderWithProviders(element, { route = '/', path = '/' } = {}) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  const result = render(
    <QueryClientProvider client={queryClient}>
      <AdjusterProvider>
        <MemoryRouter initialEntries={[route]}>
          <Routes>
            <Route path={path} element={element} />
          </Routes>
        </MemoryRouter>
      </AdjusterProvider>
    </QueryClientProvider>,
  );
  return { ...result, queryClient };
}
