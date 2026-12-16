import Box from '@mui/material/Box';
import Typography from '@mui/material/Typography';

export default function EmptyState({ title, message, action }) {
  return (
    <Box sx={{ py: 6, px: 2, textAlign: 'center' }}>
      <Typography variant="h6" component="p" gutterBottom>
        {title}
      </Typography>
      {message && (
        <Typography color="text.secondary" sx={{ mb: action ? 2 : 0 }}>
          {message}
        </Typography>
      )}
      {action}
    </Box>
  );
}
