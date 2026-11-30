import { useEffect, useRef, useState } from 'react';
import { getLayout } from '../api/booking';
import type { Layout } from '../api/booking';

export function useSeatLayout(showtime: string, token: string, enabled: boolean) {
  const [state, setState] = useState<{ layout?: Layout; refreshing: boolean; failed: boolean }>({
    refreshing: true, failed: false,
  });
  const refresh = useRef<() => void>(() => {});

  useEffect(() => {
    if (!enabled) return;
    const controller = new AbortController();
    let timer: number | undefined;
    let active = false;
    let refreshRequested = false;

    async function load() {
      active = true;
      try {
        const layout = await getLayout(showtime, token, controller.signal);
        if (!controller.signal.aborted && !refreshRequested) setState({ layout, refreshing: false, failed: false });
      } catch {
        if (!controller.signal.aborted && !refreshRequested) setState({ refreshing: false, failed: true });
      } finally {
        active = false;
        if (!controller.signal.aborted) {
          const delay = refreshRequested ? 0 : 10_000;
          refreshRequested = false;
          timer = window.setTimeout(load, delay);
        }
      }
    }

    refresh.current = () => {
      window.clearTimeout(timer);
      setState(previous => ({ ...previous, refreshing: true, failed: false }));
      if (active) refreshRequested = true;
      else void load();
    };
    void load();
    return () => {
      controller.abort();
      window.clearTimeout(timer);
    };
  }, [showtime, token, enabled]);

  return { ...state, refresh };
}
