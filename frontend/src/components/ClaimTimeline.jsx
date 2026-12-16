import ArrowRightAltIcon from '@mui/icons-material/ArrowRightAlt';
import Skeleton from '@mui/material/Skeleton';
import Stack from '@mui/material/Stack';
import Table from '@mui/material/Table';
import TableBody from '@mui/material/TableBody';
import TableCell from '@mui/material/TableCell';
import TableContainer from '@mui/material/TableContainer';
import TableHead from '@mui/material/TableHead';
import TableRow from '@mui/material/TableRow';
import { EVENT_TYPE_LABELS } from '../constants';
import { useClaimTimeline } from '../hooks/useClaimQueries';
import { formatDateTime } from '../utils/format';
import EmptyState from './EmptyState';
import ErrorState from './ErrorState';
import StatusChip from './StatusChip';

const HEADERS = ['Time', 'Event', 'Status', 'Details', 'By'];

/** Claim events from GET /api/claims/{id}/timeline, newest first (backend order). */
export default function ClaimTimeline({ claimId }) {
  const { data: events, error, isPending, isError, refetch } = useClaimTimeline(claimId);

  if (isError) {
    return <ErrorState error={error} onRetry={refetch} title="Could not load timeline" />;
  }
  if (!isPending && events.length === 0) {
    return <EmptyState title="No events yet" />;
  }

  return (
    <TableContainer>
      <Table size="small" aria-label="Timeline">
        <TableHead>
          <TableRow>
            {HEADERS.map((header) => (
              <TableCell key={header} sx={{ fontWeight: 600 }}>
                {header}
              </TableCell>
            ))}
          </TableRow>
        </TableHead>
        <TableBody>
          {isPending
            ? Array.from({ length: 4 }, (_, row) => (
                <TableRow key={row}>
                  {HEADERS.map((header) => (
                    <TableCell key={header}>
                      <Skeleton variant="text" />
                    </TableCell>
                  ))}
                </TableRow>
              ))
            : events.map((event) => (
                <TableRow key={event.id}>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>{formatDateTime(event.createdAt)}</TableCell>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>
                    {EVENT_TYPE_LABELS[event.eventType] ?? event.eventType}
                  </TableCell>
                  <TableCell>
                    {event.toStatus ? (
                      <Stack direction="row" spacing={0.5} sx={{ alignItems: 'center' }}>
                        {event.fromStatus && <StatusChip status={event.fromStatus} />}
                        {event.fromStatus && <ArrowRightAltIcon fontSize="small" color="action" />}
                        <StatusChip status={event.toStatus} />
                      </Stack>
                    ) : (
                      '—'
                    )}
                  </TableCell>
                  <TableCell sx={{ wordBreak: 'break-word' }}>{event.details ?? '—'}</TableCell>
                  <TableCell sx={{ whiteSpace: 'nowrap' }}>{event.actor}</TableCell>
                </TableRow>
              ))}
        </TableBody>
      </Table>
    </TableContainer>
  );
}
