import Chip from '@mui/material/Chip';
import Tooltip from '@mui/material/Tooltip';
import { DAYS_OPEN_WARNING } from '../constants';

/** Red when the claim has been open more than 30 days. */
export default function DaysOpenBadge({ days, size = 'small' }) {
  const overdue = days > DAYS_OPEN_WARNING;
  const chip = (
    <Chip
      label={`${days} ${days === 1 ? 'day' : 'days'}`}
      color={overdue ? 'error' : 'default'}
      variant={overdue ? 'filled' : 'outlined'}
      size={size}
    />
  );
  return overdue ? <Tooltip title={`Open more than ${DAYS_OPEN_WARNING} days`}>{chip}</Tooltip> : chip;
}
