export const ADJUSTERS = ['adj-001', 'adj-002', 'adj-003'];

export const STATUSES = [
  'FNOL',
  'UNDER_REVIEW',
  'AWAITING_INFO',
  'APPROVED',
  'REJECTED',
  'IN_REPAIR',
  'SETTLED',
  'CLOSED',
  'REOPENED',
];

export const STATUS_LABELS = {
  FNOL: 'FNOL',
  UNDER_REVIEW: 'Under review',
  AWAITING_INFO: 'Awaiting info',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  IN_REPAIR: 'In repair',
  SETTLED: 'Settled',
  CLOSED: 'Closed',
  REOPENED: 'Reopened',
};

/** Finished claims: days open is shown as plain text, never as an urgent red badge. */
export const FINISHED_STATUSES = ['SETTLED', 'CLOSED', 'REJECTED'];

export const RESERVE_CATEGORIES = ['INDEMNITY', 'EXPENSE'];

export const CATEGORY_LABELS = {
  INDEMNITY: 'Indemnity',
  EXPENSE: 'Expense',
};

export const EVENT_TYPE_LABELS = {
  CLAIM_CREATED: 'Claim created',
  ADJUSTER_ASSIGNED: 'Adjuster assigned',
  STATUS_CHANGED: 'Status changed',
  RESERVE_ADJUSTED: 'Reserve adjusted',
  PAYMENT_RECORDED: 'Payment recorded',
  DOCUMENT_UPLOADED: 'Document uploaded',
  MESSAGE_SENT: 'Message sent',
  MESSAGE_RECEIVED: 'Message received',
};

/** Same order as the backend's default sort. */
export const PRIORITIES = ['URGENT', 'HIGH', 'MEDIUM', 'LOW'];

export const PRIORITY_LABELS = {
  URGENT: 'Urgent',
  HIGH: 'High',
  MEDIUM: 'Medium',
  LOW: 'Low',
};

export const MARKETS = ['SG', 'HK', 'MY', 'TH', 'ID', 'PH'];

const MARKET_NAMES = {
  SG: 'Singapore',
  HK: 'Hong Kong',
  MY: 'Malaysia',
  TH: 'Thailand',
  ID: 'Indonesia',
  PH: 'Philippines',
};

/** "Singapore (SG)". Unknown codes are shown as they are. */
export function marketLabel(code) {
  return MARKET_NAMES[code] ? `${MARKET_NAMES[code]} (${code})` : code;
}

/** Used by the market filter dropdown: { SG: 'Singapore (SG)', ... } */
export const MARKET_LABELS = Object.fromEntries(MARKETS.map((code) => [code, marketLabel(code)]));

export const TYPES = ['MOTOR', 'PROPERTY'];

export const TYPE_LABELS = {
  MOTOR: 'Motor',
  PROPERTY: 'Property',
};

export const PAGE_SIZES = [10, 20, 50];
export const DEFAULT_PAGE_SIZE = 20;

/** Claims open longer than this get a red "days open" badge. */
export const DAYS_OPEN_WARNING = 30;
