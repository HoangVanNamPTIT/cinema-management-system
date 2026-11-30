import { useRef, useState } from 'react';
import { catalogProblem } from '../api/adminCatalog';
import { useSession } from '../auth/session';

export function useAdminToken() {
  return useSession().session!.accessToken;
}

export function useCatalogWrite() {
  const [notice, setNotice] = useState('');
  const [error, setError] = useState('');
  const [pending, setPending] = useState(false);
  const busy = useRef(false);

  async function save(action: () => Promise<void>, message: string, done: () => void) {
    if (busy.current) return;
    busy.current = true;
    setPending(true);
    setNotice('');
    setError('');
    try {
      await action();
      setNotice(message);
      done();
    } catch (failure) {
      setError(catalogProblem(failure));
    } finally {
      setPending(false);
      busy.current = false;
    }
  }
  return { notice, error, pending, save };
}

export function CatalogFeedback({ notice, error }: { notice: string; error: string }) {
  return <>{notice && <p role="status">{notice}</p>}{error && <p role="alert">{error}</p>}</>;
}
