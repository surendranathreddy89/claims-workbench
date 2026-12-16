import Chip from '@mui/material/Chip';
import Tooltip from '@mui/material/Tooltip';
import Typography from '@mui/material/Typography';
import { DAYS_OPEN_WARNING, FINISHED_STATUSES } from '../constants';

/**
 * Active claims: red badge when open more than 30 days.
 * Finished claims (SETTLED, CLOSED, REJECTED): plain grey text, because they need no action.
 */
export default function DaysOpenBadge({ days, status, size = 'small' }) {
  const label = `${days} ${days === 1 ? 'day' : 'days'}`;

  if (FINISHED_STATUSES.includes(status)) {
    return (
      <Typography component="span" variant={size === 'small' ? 'body2' : 'body1'} color="text.secondary">
        {label}
      </Typography>
    );
  }

  const overdue = days > DAYS_OPEN_WARNING;
  const chip = (
    <Chip
      label={label}
      color={overdue ? 'error' : 'default'}
      variant={overdue ? 'filled' : 'outlined'}
      size={size}
    />
  );
  return overdue ? <Tooltip title={`Open more than ${DAYS_OPEN_WARNING} days`}>{chip}</Tooltip> : chip;
}
