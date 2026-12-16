import { createContext, useCallback, useContext, useMemo, useState } from 'react';
import { setAdjusterId as setApiAdjusterId } from '../api/claimsApi';
import { ADJUSTERS } from '../constants';

/**
 * The "logged in" adjuster, chosen in the top bar. A stand-in for real authentication.
 * Kept in React state and also in localStorage so a page refresh keeps the choice.
 * The API module is updated synchronously, so the very first request already has the header.
 */
const AdjusterContext = createContext(null);

const STORAGE_KEY = 'claims-workbench.adjusterId';

function initialAdjusterId() {
  const saved = window.localStorage.getItem(STORAGE_KEY);
  return ADJUSTERS.includes(saved) ? saved : ADJUSTERS[0];
}

export function AdjusterProvider({ children }) {
  const [adjusterId, setAdjusterIdState] = useState(() => {
    const id = initialAdjusterId();
    setApiAdjusterId(id);
    return id;
  });

  const setAdjusterId = useCallback((id) => {
    setApiAdjusterId(id);
    window.localStorage.setItem(STORAGE_KEY, id);
    setAdjusterIdState(id);
  }, []);

  const value = useMemo(() => ({ adjusterId, setAdjusterId }), [adjusterId, setAdjusterId]);

  return <AdjusterContext.Provider value={value}>{children}</AdjusterContext.Provider>;
}

export function useAdjuster() {
  const context = useContext(AdjusterContext);
  if (!context) {
    throw new Error('useAdjuster must be used inside <AdjusterProvider>');
  }
  return context;
}
