import Alert from '@mui/material/Alert';
import { isConflict } from '../hooks/useClaimQueries';

/**
 * The server's ProblemDetail message (400 validation, 422 business rule, 5xx, network),
 * shown right under the form that caused it. 409 is not shown here: the page shows one
 * conflict banner for the whole claim instead.
 */
export default function FormError({ error }) {
  if (!error || isConflict(error)) {
    return null;
  }
  return (
    <Alert severity="error" sx={{ mt: 1.5 }} role="alert">
      {error.message}
    </Alert>
  );
}
