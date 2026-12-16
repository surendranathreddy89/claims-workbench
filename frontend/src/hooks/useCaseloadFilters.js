import { useCallback, useMemo } from 'react';
import { useSearchParams } from 'react-router';
import { DEFAULT_PAGE_SIZE, MARKETS, PAGE_SIZES, PRIORITIES, STATUSES, TYPES } from '../constants';

/**
 * Caseload filters live in the URL query, e.g. /?status=FNOL&status=UNDER_REVIEW&market=SG&mine=1&page=2
 * so a filtered view can be bookmarked, shared, and survives back/forward and refresh.
 * Unknown values in the URL are ignored instead of being sent to the API.
 */
const MULTI_VALUE = {
  status: STATUSES,
  priority: PRIORITIES,
  market: MARKETS,
  type: TYPES,
};

function readFilters(searchParams) {
  const filters = {};
  for (const [name, allowed] of Object.entries(MULTI_VALUE)) {
    filters[name] = searchParams.getAll(name).filter((value) => allowed.includes(value));
  }
  filters.mine = searchParams.get('mine') === '1';

  const page = Number.parseInt(searchParams.get('page') ?? '', 10);
  filters.page = Number.isInteger(page) && page > 0 ? page : 0;

  const size = Number.parseInt(searchParams.get('size') ?? '', 10);
  filters.size = PAGE_SIZES.includes(size) ? size : DEFAULT_PAGE_SIZE;
  return filters;
}

function writeFilters(filters) {
  const params = new URLSearchParams();
  for (const name of Object.keys(MULTI_VALUE)) {
    filters[name].forEach((value) => params.append(name, value));
  }
  if (filters.mine) params.set('mine', '1');
  if (filters.page > 0) params.set('page', String(filters.page));
  if (filters.size !== DEFAULT_PAGE_SIZE) params.set('size', String(filters.size));
  return params;
}

export function useCaseloadFilters() {
  const [searchParams, setSearchParams] = useSearchParams();
  const filters = useMemo(() => readFilters(searchParams), [searchParams]);

  const update = useCallback(
    (changes) => setSearchParams(writeFilters({ ...filters, ...changes })),
    [filters, setSearchParams],
  );

  /** Any filter change goes back to the first page. */
  const setFilter = useCallback((name, value) => update({ [name]: value, page: 0 }), [update]);
  const setPage = useCallback((page) => update({ page }), [update]);
  const setSize = useCallback((size) => update({ size, page: 0 }), [update]);
  const clearFilters = useCallback(
    () => update({ status: [], priority: [], market: [], type: [], mine: false, page: 0 }),
    [update],
  );

  const hasFilters =
    filters.mine || Object.keys(MULTI_VALUE).some((name) => filters[name].length > 0);

  return { filters, setFilter, setPage, setSize, clearFilters, hasFilters };
}
