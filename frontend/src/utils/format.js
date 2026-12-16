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
