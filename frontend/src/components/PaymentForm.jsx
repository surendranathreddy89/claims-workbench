import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import MenuItem from '@mui/material/MenuItem';
import Stack from '@mui/material/Stack';
import TextField from '@mui/material/TextField';
import Typography from '@mui/material/Typography';
import { useState } from 'react';
import { CATEGORY_LABELS, RESERVE_CATEGORIES } from '../constants';
import { formatMoney, isZeroAmount, parseAmount, todayUtc } from '../utils/format';
import FormError from './FormError';

/**
 * Records a payment. The backend lowers the category's reserve by the same amount.
 * "More than outstanding" is checked by the backend (422), not here.
 */
export default function PaymentForm({ claim, mutation, disabled }) {
  const [category, setCategory] = useState('INDEMNITY');
  const [amountText, setAmountText] = useState('');
  const [paidDate, setPaidDate] = useState(todayUtc);
  const [errors, setErrors] = useState({});

  const saving = mutation.isPending;
  const outstanding = claim.exposure[category.toLowerCase()].outstanding;
  const maxDate = todayUtc();

  const submit = (event) => {
    event.preventDefault();
    const amount = parseAmount(amountText);
    const nextErrors = {};
    if (amount === null || isZeroAmount(amount)) {
      nextErrors.amount = 'Enter an amount greater than 0, with at most 2 decimals';
    }
    if (!paidDate) nextErrors.paidDate = 'Paid date is required';
    setErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return;

    mutation.mutate(
      { category, amount, paidDate, version: claim.version },
      { onSuccess: () => setAmountText('') },
    );
  };

  return (
    <Box component="form" onSubmit={submit} noValidate aria-label="Record payment">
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
          label={`Amount (${claim.currency})`}
          size="small"
          value={amountText}
          onChange={(event) => {
            setAmountText(event.target.value);
            setErrors((prev) => ({ ...prev, amount: undefined }));
          }}
          error={Boolean(errors.amount)}
          helperText={errors.amount ?? `Outstanding: ${formatMoney(outstanding, claim.currency)}`}
          slotProps={{ htmlInput: { inputMode: 'decimal' } }}
          disabled={saving}
        />
        <TextField
          label="Paid date"
          type="date"
          size="small"
          value={paidDate}
          onChange={(event) => {
            setPaidDate(event.target.value);
            setErrors((prev) => ({ ...prev, paidDate: undefined }));
          }}
          error={Boolean(errors.paidDate)}
          helperText={errors.paidDate}
          slotProps={{ inputLabel: { shrink: true }, htmlInput: { max: maxDate } }}
          disabled={saving}
        />
        <Box>
          <Button type="submit" variant="contained" disabled={disabled || saving}>
            {saving ? 'Saving…' : 'Record payment'}
          </Button>
        </Box>
      </Stack>
      <FormError error={mutation.error} />
      <Typography variant="caption" color="text.secondary" component="p" sx={{ mt: 1 }}>
        The outstanding reserve for the category goes down by the amount paid.
      </Typography>
    </Box>
  );
}
