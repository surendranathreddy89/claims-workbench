import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import Alert from '@mui/material/Alert';
import AlertTitle from '@mui/material/AlertTitle';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Paper from '@mui/material/Paper';
import Skeleton from '@mui/material/Skeleton';
import Stack from '@mui/material/Stack';
import Typography from '@mui/material/Typography';
import { useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link as RouterLink, useLocation, useParams } from 'react-router';
import ClaimTimeline from '../components/ClaimTimeline';
import DaysOpenBadge from '../components/DaysOpenBadge';
import ErrorState from '../components/ErrorState';
import ExposureTable from '../components/ExposureTable';
import InfoList from '../components/InfoList';
import PaymentForm from '../components/PaymentForm';
import PriorityChip from '../components/PriorityChip';
import ReserveForm from '../components/ReserveForm';
import StatusActions from '../components/StatusActions';
import StatusChip from '../components/StatusChip';
import { MARKET_LABELS, TYPE_LABELS } from '../constants';
import { claimKeys, useClaim, useClaimMutations } from '../hooks/useClaimQueries';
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

function ConflictBanner({ onReload, reloading }) {
  return (
    <Alert
      severity="warning"
      sx={{ mb: 2 }}
      action={
        <Button color="inherit" size="small" onClick={onReload} disabled={reloading}>
          {reloading ? 'Reloading…' : 'Reload'}
        </Button>
      }
    >
      <AlertTitle>This claim was updated by someone else</AlertTitle>
      Your change was not saved. Reload to see the latest version, then try again.
    </Alert>
  );
}

/** Keyed by claim id, so conflict and form state never leak from one claim to another. */
export default function ClaimDetailPage() {
  const { id } = useParams();
  return <ClaimDetail key={id} id={id} />;
}

function ClaimDetail({ id }) {
  const location = useLocation();
  const queryClient = useQueryClient();
  const { data: claim, error, isPending, isError, refetch } = useClaim(id);

  // Set when any change gets 409. Actions stay disabled until the adjuster reloads:
  // the version they hold is known to be stale, and nothing is retried automatically.
  const [conflict, setConflict] = useState(null);
  const [reloading, setReloading] = useState(false);
  const mutations = useClaimMutations(id, { onConflict: setConflict });

  const reload = async () => {
    setReloading(true);
    try {
      const [result] = await Promise.all([
        refetch(),
        queryClient.invalidateQueries({ queryKey: claimKeys.timeline(id) }),
        queryClient.invalidateQueries({ queryKey: claimKeys.lists() }),
      ]);
      if (!result.isError) {
        mutations.resetAll();
        setConflict(null);
      }
    } finally {
      setReloading(false);
    }
  };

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

  const actionsDisabled = Boolean(conflict) || mutations.isSaving;

  return (
    <Box>
      {backLink}

      {conflict && <ConflictBanner onReload={reload} reloading={reloading} />}

      <Paper variant="outlined" sx={{ p: 2, mb: 2 }}>
        <Stack direction="row" spacing={1.5} useFlexGap sx={{ flexWrap: 'wrap', alignItems: 'center' }}>
          <Typography variant="h5" component="h1" sx={{ fontFamily: 'monospace', mr: 1 }}>
            {claim.claimNumber}
          </Typography>
          <StatusChip status={claim.status} size="medium" />
          <PriorityChip priority={claim.priority} size="medium" />
          <DaysOpenBadge days={claim.daysOpen} status={claim.status} size="medium" />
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

        <Section title="Change status">
          <StatusActions claim={claim} mutation={mutations.transition} disabled={actionsDisabled} />
        </Section>

        {claim.financialChangesBlockedReason ? (
          // Rule comes from the backend (null = allowed); the forms are hidden, the reason is shown.
          <Section title="Reserves and payments">
            <Alert severity="info">{claim.financialChangesBlockedReason}</Alert>
          </Section>
        ) : (
          <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' } }}>
            <Section title="Adjust reserve">
              <ReserveForm claim={claim} mutation={mutations.reserve} disabled={actionsDisabled} />
            </Section>
            <Section title="Record payment">
              <PaymentForm claim={claim} mutation={mutations.payment} disabled={actionsDisabled} />
            </Section>
          </Box>
        )}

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

        <Section title="Timeline">
          <ClaimTimeline claimId={id} />
        </Section>
      </Stack>
    </Box>
  );
}
