import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import LinearProgress from '@mui/material/LinearProgress';
import Paper from '@mui/material/Paper';
import Skeleton from '@mui/material/Skeleton';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableContainer from '@mui/material/TableContainer';
import TableHead from '@mui/material/TableHead';
import TablePagination from '@mui/material/TablePagination';
import TableRow from '@mui/material/TableRow';
import Tooltip from '@mui/material/Tooltip';
import Typography from '@mui/material/Typography';
import { useLocation, useNavigate } from 'react-router';
import CaseloadFilters from '../components/CaseloadFilters';
import DaysOpenBadge from '../components/DaysOpenBadge';
import EmptyState from '../components/EmptyState';
import ErrorState from '../components/ErrorState';
import PriorityChip from '../components/PriorityChip';
import StatusChip from '../components/StatusChip';
import { marketLabel, PAGE_SIZES, TYPE_LABELS } from '../constants';
import { useAdjuster } from '../context/AdjusterContext';
import { useCaseloadFilters } from '../hooks/useCaseloadFilters';
import { useClaimList } from '../hooks/useClaimQueries';
import { formatMoney } from '../utils/format';

const COLUMNS = [
  { key: 'claimNumber', label: 'Claim number' },
  { key: 'claimant', label: 'Claimant' },
  { key: 'type', label: 'Type' },
  { key: 'market', label: 'Market' },
  { key: 'status', label: 'Status' },
  { key: 'priority', label: 'Priority' },
  { key: 'daysOpen', label: 'Days open' },
  // Money columns read left to right: paid + outstanding = incurred.
  { key: 'paid', label: 'Paid', align: 'right', tooltip: 'Already paid out' },
  { key: 'outstanding', label: 'Outstanding', align: 'right', tooltip: 'Still expected to pay' },
  { key: 'incurred', label: 'Incurred', align: 'right', tooltip: 'Total expected cost (paid + outstanding)' },
];

/** Header label; columns with a tooltip get a dotted underline as a hint. */
function HeaderLabel({ column }) {
  if (!column.tooltip) {
    return column.label;
  }
  return (
    <Tooltip title={column.tooltip}>
      <Box component="span" sx={{ borderBottom: '1px dotted', cursor: 'help' }}>
        {column.label}
      </Box>
    </Tooltip>
  );
}

function SkeletonRows({ rows }) {
  return Array.from({ length: rows }, (_, row) => (
    <TableRow key={row}>
      {COLUMNS.map((column) => (
        <TableCell key={column.key} align={column.align}>
          <Skeleton variant="text" />
        </TableCell>
      ))}
    </TableRow>
  ));
}

function ClaimRow({ claim, onOpen }) {
  return (
    <TableRow
      hover
      tabIndex={0}
      sx={{ cursor: 'pointer' }}
      onClick={() => onOpen(claim.id)}
      onKeyDown={(event) => {
        if (event.key === 'Enter') onOpen(claim.id);
      }}
      aria-label={`Open claim ${claim.claimNumber}`}
    >
      <TableCell sx={{ fontFamily: 'monospace', whiteSpace: 'nowrap' }}>{claim.claimNumber}</TableCell>
      <TableCell>{claim.claimantName}</TableCell>
      <TableCell>{TYPE_LABELS[claim.type] ?? claim.type}</TableCell>
      <TableCell sx={{ whiteSpace: 'nowrap' }}>{marketLabel(claim.market)}</TableCell>
      <TableCell>
        <StatusChip status={claim.status} />
      </TableCell>
      <TableCell>
        <PriorityChip priority={claim.priority} />
      </TableCell>
      <TableCell>
        <DaysOpenBadge days={claim.daysOpen} status={claim.status} />
      </TableCell>
      <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
        {formatMoney(claim.paid, claim.currency)}
      </TableCell>
      <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
        {formatMoney(claim.outstanding, claim.currency)}
      </TableCell>
      <TableCell align="right" sx={{ whiteSpace: 'nowrap' }}>
        {formatMoney(claim.incurred, claim.currency)}
      </TableCell>
    </TableRow>
  );
}

export default function CaseloadPage() {
  const { filters, setFilter, setPage, setSize, clearFilters, hasFilters } = useCaseloadFilters();
  const { adjusterId } = useAdjuster();
  const { data, error, isPending, isError, isFetching, refetch } = useClaimList(filters);
  const navigate = useNavigate();
  const location = useLocation();

  // Remember the filtered list URL so "Back to caseload" on the detail page returns here.
  const openClaim = (id) => navigate(`/claims/${id}`, { state: { from: location.search } });

  let body;
  if (isPending) {
    body = <SkeletonRows rows={8} />;
  } else if (isError) {
    body = (
      <TableRow>
        <TableCell colSpan={COLUMNS.length} sx={{ border: 0 }}>
          <ErrorState error={error} onRetry={refetch} title="Could not load claims" />
        </TableCell>
      </TableRow>
    );
  } else if (data.content.length === 0 && data.totalElements > 0) {
    // e.g. ?page=99 from an old bookmark
    body = (
      <TableRow>
        <TableCell colSpan={COLUMNS.length} sx={{ border: 0 }}>
          <EmptyState
            title="This page is empty"
            message={`There are ${data.totalElements} matching claims on earlier pages.`}
            action={
              <Button variant="outlined" onClick={() => setPage(0)}>
                Go to first page
              </Button>
            }
          />
        </TableCell>
      </TableRow>
    );
  } else if (data.content.length === 0) {
    body = (
      <TableRow>
        <TableCell colSpan={COLUMNS.length} sx={{ border: 0 }}>
          <EmptyState
            title="No claims found"
            message={
              filters.mine
                ? `No claims assigned to ${adjusterId} match these filters.`
                : 'No claims match these filters.'
            }
            action={
              hasFilters ? (
                <Button variant="outlined" onClick={clearFilters}>
                  Clear filters
                </Button>
              ) : undefined
            }
          />
        </TableCell>
      </TableRow>
    );
  } else {
    body = data.content.map((claim) => <ClaimRow key={claim.id} claim={claim} onOpen={openClaim} />);
  }

  return (
    <Box>
      <Typography variant="h5" component="h1" sx={{ mb: 2 }}>
        Caseload
      </Typography>

      <CaseloadFilters filters={filters} onChange={setFilter} onClear={clearFilters} hasFilters={hasFilters} />

      <Paper variant="outlined">
        {/* Background refresh (page change, filter change) without hiding the current rows */}
        <Box sx={{ height: 4 }}>{isFetching && !isPending && <LinearProgress />}</Box>
        <TableContainer>
          <Table size="small" aria-label="Claims">
            <TableHead>
              <TableRow>
                {COLUMNS.map((column) => (
                  <TableCell key={column.key} align={column.align} sx={{ fontWeight: 600, whiteSpace: 'nowrap' }}>
                    <HeaderLabel column={column} />
                  </TableCell>
                ))}
              </TableRow>
            </TableHead>
            <TableBody>{body}</TableBody>
          </Table>
        </TableContainer>
        {data && !isError && data.totalElements > 0 && (
          <TablePagination
            component="div"
            count={data.totalElements}
            page={Math.min(filters.page, Math.max(0, data.totalPages - 1))}
            rowsPerPage={filters.size}
            rowsPerPageOptions={PAGE_SIZES}
            onPageChange={(_, page) => setPage(page)}
            onRowsPerPageChange={(event) => setSize(Number(event.target.value))}
          />
        )}
      </Paper>
    </Box>
  );
}
