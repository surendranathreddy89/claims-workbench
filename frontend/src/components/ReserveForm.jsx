import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import MenuItem from '@mui/material/MenuItem';
import Stack from '@mui/material/Stack';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useState } from 'react';
import { CATEGORY_LABELS, RESERVE_CATEGORIES } from '../constants';
import { formatMoney, parseAmount } from '../utils/format';
import FormError from './FormError';

const REASON_MAX = 500;

/**
 * Sets the NEW outstanding reserve for a category (a snapshot, not a change by an amount).
 * Client checks only the input format; business rules (incurred above coverage limit) come back as 422.
 */
export default function ReserveForm({ claim, mutation, disabled }) {
  const [category, setCategory] = useState('INDEMNITY');
  const [amountText, setAmountText] = useState('');
  const [reason, setReason] = useState('');
  const [errors, setErrors] = useState({});

  const saving = mutation.isPending;
  const current = claim.exposure[category.toLowerCase()].outstanding;

  const submit = (event) => {
    event.preventDefault();
    const amount = parseAmount(amountText);
    const nextErrors = {};
    if (amount === null) nextErrors.amount = 'Enter an amount of 0 or more, with at most 2 decimals';
    if (!reason.trim()) nextErrors.reason = 'Reason is required';
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return;

    mutation.mutate(
      { category, amount, reason: reason.trim(), version: claim.version },
      {
        onSuccess: () => {
          setAmountText('');
          setReason('');
        },
      },
    );
  };

  return (
    <Box component="form" onSubmit={submit} noValidate aria-label="Adjust reserve">
      <Stack spacing={1.5}>
        <TextField
          select
          label="Category"
          size="small"
          value={category}
          onChange={(event) => {
            setCategory(event.target.value);
            mutation.reset();
          }}
          disabled={saving}
        >
          {RESERVE_CATEGORIES.map((value) => (
            <MenuItem key={value} value={value}>
              {CATEGORY_LABELS[value]}
            </MenuItem>
          ))}
        </TextField>
        <TextField
          label={`New outstanding reserve (${claim.currency})`}
          size="small"
          value={amountText}
          onChange={(event) => {
            setAmountText(event.target.value);
            setErrors((prev) => ({ ...prev, amount: undefined }));
          }}
          error={Boolean(errors.amount)}
          helperText={errors.amount ?? `Current: ${formatMoney(current, claim.currency)}`}
          slotProps={{ htmlInput: { inputMode: 'decimal' } }}
          disabled={saving}
        />
        <TextField
          label="Reason"
          size="small"
          required
          multiline
          minRows={2}
          value={reason}
          onChange={(event) => {
            setReason(event.target.value);
            setErrors((prev) => ({ ...prev, reason: undefined }));
          }}
          error={Boolean(errors.reason)}
          helperText={errors.reason ?? `${reason.length}/${REASON_MAX}`}
          slotProps={{ htmlInput: { maxLength: REASON_MAX } }}
          disabled={saving}
        />
        <Box>
          <Button type="submit" variant="contained" disabled={disabled || saving}>
            {saving ? 'Saving…' : 'Set reserve'}
          </Button>
        </Box>
      </Stack>
      <FormError error={mutation.error} />
      <Typography variant="caption" color="text.secondary" component="p" sx={{ mt: 1 }}>
        The amount replaces the current outstanding reserve for the category.
      </Typography>
    </Box>
  );
}
