import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { server } from '../test/server';
import { renderWithProviders } from '../test/renderWithProviders';
import ClaimDetailPage from './ClaimDetailPage';

const amounts = (outstanding, paid) => ({
  outstanding,
  paid,
  incurred: (Number(outstanding) + Number(paid)).toFixed(2),
});

// Claim as GET /api/claims/{id} returns it: UNDER_REVIEW, loaded at version 3.
const claim = {
  id: 3,
  claimNumber: 'CLM-MTR-SG-2026-000003',
  type: 'MOTOR',
  market: 'SG',
  status: 'UNDER_REVIEW',
  priority: 'HIGH',
  lossDate: '2026-11-20',
  reportedDate: '2026-11-21',
  daysOpen: 25,
  assignedAdjuster: 'adj-002',
  description: 'Rear-ended at traffic light',
  currency: 'SGD',
  policy: {
    id: 3,
    policyNumber: 'POL-SG-MTR-0003',
    product: 'MOTOR',
    coverageLimit: '85000.00',
    excess: '500.00',
    currency: 'SGD',
  },
  claimant: { id: 3, name: 'Tan Wei Ming', email: 'tan@example.com', phone: '+65 9123 4567' },
  exposure: {
    indemnity: amounts('4200.00', '0.00'),
    expense: amounts('0.00', '0.00'),
    total: amounts('4200.00', '0.00'),
  },
  allowedTransitions: [
    { targetStatus: 'AWAITING_INFO', reasonRequired: true, blockedReason: null },
    { targetStatus: 'APPROVED', reasonRequired: false, blockedReason: null },
    { targetStatus: 'REJECTED', reasonRequired: true, blockedReason: null },
  ],
  financialChangesBlockedReason: null,
  version: 3,
  createdAt: '2026-11-21T02:15:00.000000Z',
  updatedAt: '2026-12-01T08:00:00.000000Z',
};

describe('ClaimDetailPage', () => {
  it('shows the conflict banner on 409 and does not retry the change', async () => {
    const transitionRequests = [];
    server.use(
      http.get('*/api/claims/3', () => HttpResponse.json(claim)),
      http.get('*/api/claims/3/timeline', () => HttpResponse.json([])),
      http.post('*/api/claims/3/transitions', async ({ request }) => {
        transitionRequests.push({
          body: await request.json(),
          adjuster: request.headers.get('X-Adjuster-Id'),
        });
        return HttpResponse.json(
          {
            type: 'about:blank',
            title: 'Conflict',
            status: 409,
            detail: 'Claim CLM-MTR-SG-2026-000003 was changed by someone else. Reload and try again.',
            requestVersion: 3,
            currentVersion: 4,
          },
          { status: 409, headers: { 'Content-Type': 'application/problem+json' } },
        );
      }),
    );
    const user = userEvent.setup();

    renderWithProviders(<ClaimDetailPage />, { route: '/claims/3', path: '/claims/:id' });

    // Buttons come from allowedTransitions in the response.
    await user.click(await screen.findByRole('button', { name: 'Move to Approved' }));
    await user.click(screen.getByRole('button', { name: 'Confirm' }));

    const title = await screen.findByText('This claim was updated by someone else');
    const banner = title.closest('[role="alert"]');
    expect(banner).not.toBeNull();
    expect(within(banner).getByRole('button', { name: 'Reload' })).toBeEnabled();

    // The change was sent once, with the version that was loaded, and not retried.
    expect(transitionRequests).toEqual([
      { body: { targetStatus: 'APPROVED', reason: null, version: 3 }, adjuster: 'adj-001' },
    ]);
    // Actions stay disabled until the adjuster reloads.
    expect(screen.getByRole('button', { name: 'Confirm' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Set reserve' })).toBeDisabled();
  });

  it('hides reserve and payment forms for a settled claim and shows the reason', async () => {
    const settled = {
      ...claim,
      status: 'SETTLED',
      allowedTransitions: [{ targetStatus: 'CLOSED', reasonRequired: false, blockedReason: null }],
      financialChangesBlockedReason: 'Claim is SETTLED, reserves and payments are not allowed',
    };
    server.use(
      http.get('*/api/claims/3', () => HttpResponse.json(settled)),
      http.get('*/api/claims/3/timeline', () => HttpResponse.json([])),
    );

    renderWithProviders(<ClaimDetailPage />, { route: '/claims/3', path: '/claims/:id' });

    expect(await screen.findByText('Claim is SETTLED, reserves and payments are not allowed')).toBeInTheDocument();
    // Market shown as full name with code.
    expect(screen.getByText(/Singapore \(SG\)/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Set reserve' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Record payment' })).not.toBeInTheDocument();
    // Status changes are unaffected.
    expect(screen.getByRole('button', { name: 'Move to Closed' })).toBeEnabled();
  });
});
