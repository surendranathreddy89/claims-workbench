import { ApiError } from './ApiError';

export { ApiError };

/**
 * All backend calls live here. Components and hooks never call fetch directly.
 * Every request carries the current adjuster in the X-Adjuster-Id header.
 */

const BASE_URL = '/api';

let currentAdjusterId = null;

/** Called by AdjusterProvider whenever the adjuster in the top bar changes. */
export function setAdjusterId(adjusterId) {
  currentAdjusterId = adjusterId;
}

async function readBody(response) {
  const text = await response.text();
  if (!text) {
    return null;
  }
  try {
    return JSON.parse(text);
  } catch {
    return { detail: text };
  }
}

async function request(path, { method = 'GET', body, signal } = {}) {
  const headers = { Accept: 'application/json, application/problem+json' };
  if (currentAdjusterId) {
    headers['X-Adjuster-Id'] = currentAdjusterId;
  }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  let response;
  try {
    // Absolute URL on the page's own origin: same request in the browser, and it also works
    // in tests, where Node's fetch rejects relative URLs.
    response = await fetch(new URL(`${BASE_URL}${path}`, window.location.origin), {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal,
    });
  } catch (error) {
    if (error?.name === 'AbortError') {
      throw error; // query was cancelled, not a real failure
    }
    throw new ApiError(0, {
      title: 'Network error',
      detail: 'Cannot reach the server. Is the backend running on port 8080?',
    });
  }

  const data = await readBody(response);
  if (!response.ok) {
    const problem = data && typeof data === 'object' ? data : {};
    throw new ApiError(response.status, {
      title: problem.title ?? response.statusText,
      status: response.status,
      ...problem,
    });
  }
  return data;
}

/**
 * GET /api/claims
 * filters: { status: [], priority: [], market: [], type: [], mine: boolean, page: number, size: number }
 */
export function listClaims(filters, { signal } = {}) {
  const query = new URLSearchParams();
  filters.status.forEach((value) => query.append('status', value));
  filters.priority.forEach((value) => query.append('priority', value));
  filters.market.forEach((value) => query.append('market', value));
  filters.type.forEach((value) => query.append('type', value));
  if (filters.mine) {
    query.set('assignee', 'me');
  }
  query.set('page', String(filters.page));
  query.set('size', String(filters.size));
  return request(`/claims?${query}`, { signal });
}

/** GET /api/claims/{id} */
export function getClaim(id, { signal } = {}) {
  return request(`/claims/${encodeURIComponent(id)}`, { signal });
}

/** GET /api/claims/{id}/timeline - claim events, newest first. */
export function getClaimTimeline(id, { signal } = {}) {
  return request(`/claims/${encodeURIComponent(id)}/timeline`, { signal });
}

/*
 * Mutations. Each one sends the claim version the adjuster loaded; the backend answers
 * 409 if someone else changed the claim since. All return the updated claim detail.
 * Money amounts are sent as decimal strings ("1180000.50"), never as JS numbers,
 * so they reach the backend's BigDecimal without passing through a floating point value.
 */

/** POST /api/claims/{id}/transitions  body { targetStatus, reason, version } */
export function transitionClaim(id, { targetStatus, reason, version }) {
  return request(`/claims/${encodeURIComponent(id)}/transitions`, {
    method: 'POST',
    body: { targetStatus, reason: reason || null, version },
  });
}

/** POST /api/claims/{id}/reserves  body { category, amount, reason, version } */
export function adjustReserve(id, { category, amount, reason, version }) {
  return request(`/claims/${encodeURIComponent(id)}/reserves`, {
    method: 'POST',
    body: { category, amount, reason, version },
  });
}

/** POST /api/claims/{id}/payments  body { category, amount, paidDate, version } */
export function recordPayment(id, { category, amount, paidDate, version }) {
  return request(`/claims/${encodeURIComponent(id)}/payments`, {
    method: 'POST',
    body: { category, amount, paidDate, version },
  });
}
