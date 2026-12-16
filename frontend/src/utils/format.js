const moneyFormats = new Map();

/**
 * "SGD 8,450.00". Uses the ISO code (not a symbol) because SGD, HKD and others all use "$".
 * One Intl.NumberFormat per currency, created once and reused.
 */
export function formatMoney(amount, currency) {
  if (amount === null || amount === undefined || !currency) {
    return '—';
  }
  let format = moneyFormats.get(currency);
  if (!format) {
    format = new Intl.NumberFormat('en', {
      style: 'currency',
      currency,
      currencyDisplay: 'code',
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    });
    moneyFormats.set(currency, format);
  }
  return format.format(Number(amount));
}

const dateFormat = new Intl.DateTimeFormat('en-GB', {
  day: '2-digit',
  month: 'short',
  year: 'numeric',
  timeZone: 'UTC',
});

/** "2026-11-03" (backend LocalDate) -> "03 Nov 2026". Formatted in UTC so the day never shifts. */
export function formatDate(isoDate) {
  if (!isoDate) {
    return '—';
  }
  return dateFormat.format(new Date(`${isoDate}T00:00:00Z`));
}

const dateTimeFormat = new Intl.DateTimeFormat('en-GB', {
  day: '2-digit',
  month: 'short',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  timeZoneName: 'short',
});

/**
 * Backend Instant ("2026-12-16T09:30:12.123456Z") -> "16 Dec 2026, 17:30 GMT+8" in the
 * adjuster's own time zone. Cut to milliseconds first: Date only promises to parse 3 decimals.
 */
export function formatDateTime(isoInstant) {
  if (!isoInstant) {
    return '—';
  }
  const millis = isoInstant.replace(/(\.\d{3})\d+/, '$1');
  const date = new Date(millis);
  return Number.isNaN(date.getTime()) ? isoInstant : dateTimeFormat.format(date);
}

/** Today as "yyyy-MM-dd" in UTC, the backend's time zone (paidDate cannot be in the future there). */
export function todayUtc() {
  return new Date().toISOString().slice(0, 10);
}

/**
 * Validates a typed money amount and returns it as a plain decimal string for the API
 * ("1,180,000.5" -> "1180000.5"), or null if it is not a valid amount (max 2 decimals).
 * Kept as a string on purpose: money never becomes a JS floating point number.
 */
export function parseAmount(text) {
  const cleaned = String(text ?? '').replace(/[,\s]/g, '');
  return /^\d{1,17}(\.\d{1,2})?$/.test(cleaned) ? cleaned : null;
}

/** True for "0", "0.00", "000.0" ... (string check, no float conversion). */
export function isZeroAmount(amount) {
  return /^0*(\.0*)?$/.test(amount);
}
