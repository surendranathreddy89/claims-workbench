import Chip from '@mui/material/Chip';
import { PRIORITY_LABELS } from '../constants';

const PRIORITY_STYLES = {
  URGENT: { color: 'error', variant: 'filled' },
  HIGH: { color: 'warning', variant: 'filled' },
  MEDIUM: { color: 'default', variant: 'filled' },
  LOW: { color: 'default', variant: 'outlined' },
};

export default function PriorityChip({ priority, size = 'small' }) {
  const style = PRIORITY_STYLES[priority] ?? PRIORITY_STYLES.LOW;
  return (
    <Chip
      label={PRIORITY_LABELS[priority] ?? priority}
      color={style.color}
      variant={style.variant}
      size={size}
    />
  );
}
