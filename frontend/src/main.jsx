import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import CssBaseline from '@mui/material/CssBaseline';
import { createTheme, ThemeProvider } from '@mui/material/styles';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { BrowserRouter } from 'react-router';
import { ApiError } from './api/claimsApi';
import App from './App';
import { AdjusterProvider } from './context/AdjusterContext';

const theme = createTheme({
  palette: {
    background: { default: '#f5f6f8' },
  },
  shape: { borderRadius: 8 },
});

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      refetchOnWindowFocus: false,
      // 4xx (bad filter, not found) will not fix itself: fail fast. Retry network/5xx twice.
      retry: (failureCount, error) =>
        !(error instanceof ApiError && error.isClientError) && failureCount < 2,
    },
  },
});

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <QueryClientProvider client={queryClient}>
        <AdjusterProvider>
          <BrowserRouter>
            <App />
          </BrowserRouter>
        </AdjusterProvider>
      </QueryClientProvider>
    </ThemeProvider>
  </StrictMode>,
);
