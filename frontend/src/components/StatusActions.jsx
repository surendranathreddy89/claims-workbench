import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Stack from '@mui/material/Stack';
import TextField from '@mui/material/TextField';
import Tooltip from '@mui/material/Tooltip';
import Typography from '@mui/material/Typography';
import { useState } from 'react';
import { STATUS_LABELS } from '../constants';
import FormError from './FormError';

const REASON_MAX = 2000;

/**
 * One button per entry in the claim's allowedTransitions (from the API, no rules here).
 * - blockedReason set: button disabled, the reason as tooltip.
 * - Clicking a button opens a confirm panel; the reason field is shown only if reasonRequired.
 */
export default function StatusActions({ claim, mutation, disabled }) {
  const [selected, setSelected] = useState(null);
  const [reason, setReason] = useState('');
  const [reasonMissing, setReasonMissing] = useState(false);

  const transitions = claim.allowedTransitions ?? [];
  const saving = mutation.isPending;
  // After a reload the claim may have moved on: only keep the panel open if the choice is still valid.
  const current = selected
    ? transitions.find((t) => t.targetStatus === selected.targetStatus && !t.blockedReason)
    : undefined;

  const choose = (transition) => {
    mutation.reset();
    setSelected(transition);
    setReason('');
    setReasonMissing(false);
  };

  const cancel = () => {
    mutation.reset();
    setSelected(null);
  };

  const submit = (event) => {
    event.preventDefault();
    if (current.reasonRequired && !reason.trim()) {
      setReasonMissing(true);
      return;
    }
    mutation.mutate(
      { targetStatus: current.targetStatus, reason: reason.trim(), version: claim.version },
      { onSuccess: () => setSelected(null) },
    );
  };

  if (transitions.length === 0) {
    return (
      <Typography variant="body2" color="text.secondary">
        No status change is possible from {STATUS_LABELS[claim.status] ?? claim.status}.
      </Typography>
    );
  }

  return (
    <Box>
      <Stack direction="row" spacing={1} useFlexGap sx={{ flexWrap: 'wrap' }}>
        {transitions.map((transition) => {
          const label = `Move to ${STATUS_LABELS[transition.targetStatus] ?? transition.targetStatus}`;
          const isSelected = selected?.targetStatus === transition.targetStatus;
          const button = (
            <Button
              variant={isSelected ? 'contained' : 'outlined'}
              disabled={disabled || saving || Boolean(transition.blockedReason)}
              onClick={() => choose(transition)}
            >
              {label}
            </Button>
          );
          // A disabled button fires no mouse events, so the tooltip needs a wrapper element.
          return transition.blockedReason ? (
            <Tooltip key={transition.targetStatus} title={transition.blockedReason}>
              <span>{button}</span>
            </Tooltip>
          ) : (
            <Box key={transition.targetStatus} component="span">
              {button}
            </Box>
          );
        })}
      </Stack>

      {current && (
        <Box component="form" onSubmit={submit} noValidate sx={{ mt: 2, maxWidth: 560 }}>
          <Typography variant="body2" sx={{ mb: 1 }}>
            Change status from <strong>{STATUS_LABELS[claim.status]}</strong> to{' '}
            <strong>{STATUS_LABELS[current.targetStatus]}</strong>?
          </Typography>
          {current.reasonRequired && (
            <TextField
              label="Reason"
              required
              fullWidth
              multiline
              minRows={2}
              value={reason}
              onChange={(event) => {
                setReason(event.target.value);
                setReasonMissing(false);
              }}
              error={reasonMissing}
              helperText={reasonMissing ? 'A reason is required for this status' : `${reason.length}/${REASON_MAX}`}
              slotProps={{ htmlInput: { maxLength: REASON_MAX } }}
              disabled={saving}
              sx={{ mb: 1.5 }}
            />
          )}
          <Stack direction="row" spacing={1}>
            <Button type="submit" variant="contained" disabled={disabled || saving}>
              {saving ? 'Savingâ€¦' : 'Confirm'}
            </Button>
            <Button onClick={cancel} disabled={saving}>
              Cancel
            </Button>
          </Stack>
          <FormError error={mutation.error} />
        </Box>
      )}
    </Box>
  );
}
