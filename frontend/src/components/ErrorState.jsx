import Alert from '@mui/material/Alert';
import AlertTitle from '@mui/material/AlertTitle';
import Button from '@mui/material/Button';

/** Shows an ApiError (title + detail from the ProblemDetail body) with an optional Retry button. */
export default function ErrorState({ error, onRetry, title }) {
  const heading = title ?? error?.problem?.title ?? 'Something went wrong';
  return (
    <Alert
      severity="error"
      action={
        onRetry ? (
          <Button color="inherit" size="small" onClick={() => onRetry()}>
            Retry
          </Button>
        ) : undefined
      }
    >
      <AlertTitle>{heading}</AlertTitle>
      {error?.message ?? 'Unexpected error'}
    </Alert>
  );
}
