import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import { formatMoney } from '../utils/format';

const ROWS = [
  { key: 'indemnity', label: 'Indemnity' },
  { key: 'expense', label: 'Expense' },
  { key: 'total', label: 'Total', total: true },
];

/** exposure = { indemnity, expense, total }, each { outstanding, paid, incurred } (from the backend). */
export default function ExposureTable({ exposure, currency }) {
  return (
    <Table size="small" aria-label="Exposure">
      <TableHead>
        <TableRow>
          <TableCell sx={{ fontWeight: 600 }}>Category</TableCell>
          <TableCell align="right" sx={{ fontWeight: 600 }}>Outstanding</TableCell>
          <TableCell align="right" sx={{ fontWeight: 600 }}>Paid</TableCell>
          <TableCell align="right" sx={{ fontWeight: 600 }}>Incurred</TableCell>
        </TableRow>
      </TableHead>
      <TableBody>
        {ROWS.map((row) => {
          const amounts = exposure[row.key];
          const sx = row.total ? { fontWeight: 600, borderBottom: 0 } : undefined;
          return (
            <TableRow key={row.key}>
              <TableCell sx={sx}>{row.label}</TableCell>
              <TableCell align="right" sx={sx}>{formatMoney(amounts.outstanding, currency)}</TableCell>
              <TableCell align="right" sx={sx}>{formatMoney(amounts.paid, currency)}</TableCell>
              <TableCell align="right" sx={sx}>{formatMoney(amounts.incurred, currency)}</TableCell>
            </TableRow>
          );
        })}
      </TableBody>
    </Table>
  );
}
