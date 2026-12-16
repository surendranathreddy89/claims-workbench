import Button from '@mui/material/Button';
import Checkbox from '@mui/material/Checkbox';
import FormControl from '@mui/material/FormControl';
import FormControlLabel from '@mui/material/FormControlLabel';
import InputLabel from '@mui/material/InputLabel';
import ListItemText from '@mui/material/ListItemText';
import MenuItem from '@mui/material/MenuItem';
import OutlinedInput from '@mui/material/OutlinedInput';
import Select from '@mui/material/Select';
import Stack from '@mui/material/Stack';
import Switch from '@mui/material/Switch';
import {
  MARKET_LABELS,
  MARKETS,
  PRIORITIES,
  PRIORITY_LABELS,
  STATUS_LABELS,
  STATUSES,
  TYPE_LABELS,
  TYPES,
} from '../constants';

function MultiSelect({ id, label, options, labels, value, onChange }) {
  const labelId = `${id}-label`;
  return (
    <FormControl size="small" sx={{ minWidth: 170, maxWidth: 260 }}>
      <InputLabel id={labelId}>{label}</InputLabel>
      <Select
        labelId={labelId}
        id={id}
        multiple
        value={value}
        onChange={(event) => {
          const next = event.target.value;
          // Keep the canonical option order, whatever order the user clicked in.
          const selected = typeof next === 'string' ? next.split(',') : next;
          onChange(options.filter((option) => selected.includes(option)));
        }}
        input={<OutlinedInput label={label} />}
        renderValue={(selected) => selected.map((option) => labels[option] ?? option).join(', ')}
      >
        {options.map((option) => (
          <MenuItem key={option} value={option} dense>
            <Checkbox size="small" checked={value.includes(option)} />
            <ListItemText primary={labels[option] ?? option} />
          </MenuItem>
        ))}
      </Select>
    </FormControl>
  );
}

export default function CaseloadFilters({ filters, onChange, onClear, hasFilters }) {
  return (
    <Stack direction="row" spacing={2} useFlexGap sx={{ flexWrap: 'wrap', alignItems: 'center', mb: 2 }}>
      <MultiSelect
        id="filter-status"
        label="Status"
        options={STATUSES}
        labels={STATUS_LABELS}
        value={filters.status}
        onChange={(value) => onChange('status', value)}
      />
      <MultiSelect
        id="filter-priority"
        label="Priority"
        options={PRIORITIES}
        labels={PRIORITY_LABELS}
        value={filters.priority}
        onChange={(value) => onChange('priority', value)}
      />
      <MultiSelect
        id="filter-market"
        label="Market"
        options={MARKETS}
        labels={MARKET_LABELS}
        value={filters.market}
        onChange={(value) => onChange('market', value)}
      />
      <MultiSelect
        id="filter-type"
        label="Type"
        options={TYPES}
        labels={TYPE_LABELS}
        value={filters.type}
        onChange={(value) => onChange('type', value)}
      />
      <FormControlLabel
        control={
          <Switch checked={filters.mine} onChange={(event) => onChange('mine', event.target.checked)} />
        }
        label="My claims only"
      />
      {hasFilters && (
        <Button onClick={onClear} size="small">
          Clear filters
        </Button>
      )}
    </Stack>
  );
}
