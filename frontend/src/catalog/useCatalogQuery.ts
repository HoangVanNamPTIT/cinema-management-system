import { useEffect, useState } from 'react';

type Result<T> = { value: T; error?: never } | { value?: never; error: unknown };

export function useCatalogQuery<T>(load: (signal: AbortSignal) => Promise<T>) {
  const [attempt, setAttempt] = useState(0);
  const [finished, setFinished] = useState<{ load: typeof load; attempt: number; result: Result<T> }>();
  useEffect(() => {
    const controller = new AbortController();
    function finish(result: Result<T>) {
      if (!controller.signal.aborted) setFinished({ load, attempt, result });
    }
    load(controller.signal).then(value => finish({ value }), error => finish({ error }));
    return () => controller.abort();
  }, [load, attempt]);
  return {
    result: finished?.load === load && finished.attempt === attempt ? finished.result : undefined,
    retry: () => setAttempt(previous => previous + 1),
  };
}
