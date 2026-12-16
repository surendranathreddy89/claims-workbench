import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  adjustReserve,
  ApiError,
  getClaim,
  getClaimTimeline,
  listClaims,
  recordPayment,
  transitionClaim,
} from '../api/claimsApi';
import { useAdjuster } from '../context/AdjusterContext';

/**
 * Query keys in one place, so mutations can invalidate them.
 * The list key includes the adjuster only for "my claims", because only then does
 * the result depend on the X-Adjuster-Id header.
 */
export const claimKeys = {
  all: ['claims'],
  lists: () => ['claims', 'list'],
  list: (filters, adjusterId) => ['claims', 'list', filters, filters.mine ? adjusterId : null],
  detail: (id) => ['claims', 'detail', String(id)],
  timeline: (id) => ['claims', 'timeline', String(id)],
};

export function useClaimList(filters) {
  const { adjusterId } = useAdjuster();
  return useQuery({
    queryKey: claimKeys.list(filters, adjusterId),
    queryFn: ({ signal }) => listClaims(filters, { signal }),
    // Keep showing the current page while the next page / filter result loads.
    placeholderData: keepPreviousData,
  });
}

export function useClaim(id) {
  return useQuery({
    queryKey: claimKeys.detail(id),
    queryFn: ({ signal }) => getClaim(id, { signal }),
  });
}

export function useClaimTimeline(id) {
  return useQuery({
    queryKey: claimKeys.timeline(id),
    queryFn: ({ signal }) => getClaimTimeline(id, { signal }),
  });
}

export function isConflict(error) {
  return error instanceof ApiError && error.status === 409;
}

/**
 * The three claim changes. Each takes the payload including the loaded `version`.
 * On success: the response is the updated claim, so it goes straight into the detail cache
 * (new version included), then timeline and caseload lists are refetched.
 * On 409: onConflict is called. Mutations never retry (TanStack default), so a stale
 * version is never re-sent automatically.
 */
export function useClaimMutations(id, { onConflict } = {}) {
  const queryClient = useQueryClient();

  const options = {
    onSuccess: (claim) => {
      queryClient.setQueryData(claimKeys.detail(id), claim);
      return Promise.all([
        queryClient.invalidateQueries({ queryKey: claimKeys.timeline(id) }),
        queryClient.invalidateQueries({ queryKey: claimKeys.lists() }),
      ]);
    },
    onError: (error) => {
      if (isConflict(error)) {
        onConflict?.(error);
      }
    },
  };

  const transition = useMutation({ mutationFn: (payload) => transitionClaim(id, payload), ...options });
  const reserve = useMutation({ mutationFn: (payload) => adjustReserve(id, payload), ...options });
  const payment = useMutation({ mutationFn: (payload) => recordPayment(id, payload), ...options });

  return {
    transition,
    reserve,
    payment,
    isSaving: transition.isPending || reserve.isPending || payment.isPending,
    resetAll: () => {
      transition.reset();
      reserve.reset();
      payment.reset();
    },
  };
}
