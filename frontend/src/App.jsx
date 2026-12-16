import AppBar from '@mui/material/AppBar';
import Box from '@mui/material/Box';
import Button from '@mui/material/Button';
import Container from '@mui/material/Container';
import Link from '@mui/material/Link';
import MenuItem from '@mui/material/MenuItem';
import TextField from '@mui/material/TextField';
import Toolbar from '@mui/material/Toolbar';
import Typography from '@mui/material/Typography';
import { Link as RouterLink, Route, Routes } from 'react-router';
import EmptyState from './components/EmptyState';
import { ADJUSTERS } from './constants';
import { useAdjuster } from './context/AdjusterContext';
import CaseloadPage from './pages/CaseloadPage';
import ClaimDetailPage from './pages/ClaimDetailPage';

function AdjusterSelect() {
  const { adjusterId, setAdjusterId } = useAdjuster();
  return (
    <TextField
      select
      size="small"
      label="Adjuster"
      value={adjusterId}
      onChange={(event) => setAdjusterId(event.target.value)}
      sx={{
        minWidth: 140,
        '& .MuiInputBase-root': { bgcolor: 'background.paper' },
        '& .MuiInputLabel-root.MuiInputLabel-shrink': { color: 'common.white' },
      }}
    >
      {ADJUSTERS.map((id) => (
        <MenuItem key={id} value={id}>
          {id}
        </MenuItem>
      ))}
    </TextField>
  );
}

function NotFoundPage() {
  return (
    <EmptyState
      title="Page not found"
      action={
        <Button component={RouterLink} to="/" variant="outlined">
          Go to caseload
        </Button>
      }
    />
  );
}

export default function App() {
  return (
    <>
      <AppBar position="sticky" elevation={0}>
        <Toolbar sx={{ gap: 2 }}>
          <Link component={RouterLink} to="/" color="inherit" underline="none">
            <Typography variant="h6" component="span">
              Claims Workbench
            </Typography>
          </Link>
          <Box sx={{ flexGrow: 1 }} />
          <AdjusterSelect />
        </Toolbar>
      </AppBar>
      <Container maxWidth="xl" component="main" sx={{ py: 3 }}>
        <Routes>
          <Route path="/" element={<CaseloadPage />} />
          <Route path="/claims/:id" element={<ClaimDetailPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </Container>
    </>
  );
}
