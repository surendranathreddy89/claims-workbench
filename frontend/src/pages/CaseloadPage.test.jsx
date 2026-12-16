import { screen, within } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { server } from '../test/server';
import { renderWithProviders } from '../test/renderWithProviders';
import CaseloadPage from './CaseloadPage';

// One row as GET /api/claims returns it (claim 21, Thailand, THB).
const page = {
  content: [
    {
      id: 21,
      claimNumber: 'CLM-PRP-TH-2026-000002',
      claimantName: 'Somchai Wongsakul',
      type: 'PROPERTY',
      market: 'TH',
      status: 'IN_REPAIR',
      priority: 'HIGH',
      daysOpen: 12,
      outstanding: 1925000.0,
      paid: 535000.0,
      incurred: 2460000.0,
      currency: 'THB',
    },
  ],
  page: 0,
  size: 20,
  totalElements: 1,
  totalPages: 1,
};

describe('CaseloadPage', () => {
  it('shows paid, outstanding and incurred in that order, with header tooltips and full market name', async () => {
    server.use(http.get('*/api/claims', () => HttpResponse.json(page)));

    renderWithProviders(<CaseloadPage />);

    const row = await screen.findByRole('row', { name: /Open claim CLM-PRP-TH-2026-000002/ });
    const headers = screen.getAllByRole('columnheader').map((cell) => cell.textContent);
    expect(headers.slice(-3)).toEqual(['Paid', 'Outstanding', 'Incurred']);

    // Intl puts a non-breaking space between currency code and number; compare with a plain space.
    const cells = within(row)
      .getAllByRole('cell')
      .map((cell) => cell.textContent.replace(/ /g, ' '));
    expect(cells.slice(-3)).toEqual(['THB 535,000.00', 'THB 1,925,000.00', 'THB 2,460,000.00']);
    expect(cells).toContain('Thailand (TH)');

    // MUI Tooltip labels its child with the tooltip text.
    expect(screen.getByLabelText('Already paid out')).toHaveTextContent('Paid');
    expect(screen.getByLabelText('Still expected to pay')).toHaveTextContent('Outstanding');
    expect(screen.getByLabelText('Total expected cost (paid + outstanding)')).toHaveTextContent('Incurred');
  });
});
