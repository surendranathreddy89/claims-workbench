import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { getClaim, listClaims } from '../api/claimsApi';
import { useAdjuster } from '../context/AdjusterContext';

/**
 * Query keys in one place, so later mutations can invalidate them.
 * The list key includes the adjuster only for "my claims", because only then does
 * the result depend on the X-Adjuster-Id header.
 */
export const claimKeys = {
  all: ['claims'],
  lists: () => ['claims', 'list'],
  list: (filters, adjusterId) => ['claims', 'list', filters, filters.mine ? adjusterId : null],
  detail: (id) => ['claims', 'detail', String(id)],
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
