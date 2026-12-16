import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Paper from '@mui/material/Paper';
import Skeleton from '@mui/material/Skeleton';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { Link as RouterLink, useLocation, useParams } from 'react-router';
import DaysOpenBadge from '../components/DaysOpenBadge';
import ErrorState from '../components/ErrorState';
import ExposureTable from '../components/ExposureTable';
import InfoList from '../components/InfoList';
import PriorityChip from '../components/PriorityChip';
import StatusChip from '../components/StatusChip';
import { MARKET_LABELS, TYPE_LABELS } from '../constants';
import { useClaim } from '../hooks/useClaimQueries';
import { formatDate, formatMoney } from '../utils/format';

function Section({ title, children }) {
  return (
    <Paper variant="outlined" sx={{ p: 2 }}>
      <Typography variant="subtitle1" component="h2" sx={{ fontWeight: 600, mb: 1.5 }}>
        {title}
      </Typography>
      {children}
    </Paper>
  );
}

function DetailSkeleton() {
  return (
    <Stack spacing={2}>
      <Skeleton variant="rounded" height={88} />
      <Skeleton variant="rounded" height={160} />
      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' } }}>
        <Skeleton variant="rounded" height={140} />
        <Skeleton variant="rounded" height={140} />
      </Box>
    </Stack>
  );
}

export default function ClaimDetailPage() {
  const { id } = useParams();
  const location = useLocation();
  const { data: claim, error, isPending, isError, refetch } = useClaim(id);

  const backTo = `/${location.state?.from ?? ''}`;
  const backLink = (
    <Button component={RouterLink} to={backTo} startIcon={<ArrowBackIcon />} sx={{ mb: 2 }}>
      Back to caseload
    </Button>
  );

  if (isPending) {
    return (
      <Box>
        {backLink}
        <DetailSkeleton />
      </Box>
    );
  }

  if (isError) {
    return (
      <Box>
        {backLink}
        {error.isNotFound ? (
          <ErrorState error={error} title="Claim not found" />
        ) : (
          <ErrorState error={error} onRetry={refetch} title="Could not load claim" />
        )}
      </Box>
    );
  }

  return (
    <Box>
      {backLink}

      <Paper variant="outlined" sx={{ p: 2, mb: 2 }}>
        <Stack direction="row" spacing={1.5} useFlexGap sx={{ flexWrap: 'wrap', alignItems: 'center' }}>
          <Typography variant="h5" component="h1" sx={{ fontFamily: 'monospace', mr: 1 }}>
            {claim.claimNumber}
          </Typography>
          <StatusChip status={claim.status} size="medium" />
          <PriorityChip priority={claim.priority} size="medium" />
          <DaysOpenBadge days={claim.daysOpen} size="medium" />
        </Stack>
        <Typography color="text.secondary" sx={{ mt: 1 }}>
          {TYPE_LABELS[claim.type]} · {MARKET_LABELS[claim.market] ?? claim.market} · Assigned to{' '}
          <strong>{claim.assignedAdjuster ?? 'nobody (unassigned)'}</strong>
        </Typography>
        <Typography sx={{ mt: 1.5 }}>{claim.description}</Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 1 }}>
          Loss date {formatDate(claim.lossDate)} · Reported {formatDate(claim.reportedDate)}
        </Typography>
      </Paper>

      <Stack spacing={2}>
        <Section title={`Exposure (${claim.currency})`}>
          <ExposureTable exposure={claim.exposure} currency={claim.currency} />
        </Section>

        <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' } }}>
          <Section title="Policy">
            <InfoList
              items={[
                { label: 'Policy number', value: claim.policy.policyNumber },
                { label: 'Product', value: TYPE_LABELS[claim.policy.product] ?? claim.policy.product },
                { label: 'Coverage limit', value: formatMoney(claim.policy.coverageLimit, claim.policy.currency) },
                { label: 'Excess', value: formatMoney(claim.policy.excess, claim.policy.currency) },
              ]}
            />
          </Section>
          <Section title="Claimant">
            <InfoList
              items={[
                { label: 'Name', value: claim.claimant.name },
                { label: 'Email', value: claim.claimant.email },
                { label: 'Phone', value: claim.claimant.phone },
              ]}
            />
          </Section>
        </Box>
      </Stack>
    </Box>
  );
}
