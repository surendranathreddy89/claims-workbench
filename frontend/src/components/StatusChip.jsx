import Chip from '@mui/material/Chip';
import { STATUS_LABELS } from '../constants';

const STATUS_COLORS = {
  FNOL: { color: 'info', variant: 'filled' },
  UNDER_REVIEW: { color: 'primary', variant: 'filled' },
  AWAITING_INFO: { color: 'warning', variant: 'filled' },
  APPROVED: { color: 'success', variant: 'filled' },
  REJECTED: { color: 'error', variant: 'filled' },
  IN_REPAIR: { color: 'secondary', variant: 'filled' },
  SETTLED: { color: 'success', variant: 'outlined' },
  CLOSED: { color: 'default', variant: 'outlined' },
  REOPENED: { color: 'warning', variant: 'outlined' },
};

export default function StatusChip({ status, size = 'small' }) {
  const style = STATUS_COLORS[status] ?? { color: 'default', variant: 'outlined' };
  return (
    <Chip
      label={STATUS_LABELS[status] ?? status}
      color={style.color}
      variant={style.variant}
      size={size}
    />
  );
}
