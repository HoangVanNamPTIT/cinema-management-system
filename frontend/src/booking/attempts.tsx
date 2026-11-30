import { createContext, useContext, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { submitBooking } from '../api/booking';
import type { BookingResult, Request } from '../api/booking';

type Attempt = { request: Request; result: BookingResult | { kind: 'sending' } };
const Attempts = createContext<{
  entries: Record<string, Attempt>;
  send: (scope: string, request: Request, token: string, replay: boolean) => void;
} | null>(null);

export function BookingAttempts({ children }: { children: ReactNode }) {
  const [entries, setEntries] = useState<Record<string, Attempt>>({});
  const active = useRef(new Set<string>());

  async function send(scope: string, request: Request, token: string, replay: boolean) {
    if (active.current.has(scope)) return;
    active.current.add(scope);
    setEntries(previous => ({ ...previous, [scope]: { request, result: { kind: 'sending' } } }));
    let result: BookingResult;
    try {
      // Only the nonsecret key survives a reload. The exact seat context stays in this SPA session.
      sessionStorage.setItem(scope, request.key);
      result = await submitBooking(request, token, replay);
      if (result.kind === 'order' || result.kind === 'rejected') sessionStorage.removeItem(scope);
    } catch {
      result = { kind: 'unknown', message: 'Request state could not be saved. Check this request again.' };
    } finally {
      active.current.delete(scope);
    }
    setEntries(previous => ({ ...previous, [scope]: { request, result } }));
  }

  return <Attempts.Provider value={{ entries, send }}>{children}</Attempts.Provider>;
}

export function useBookingAttempt(owner: string, showtime: string) {
  const store = useContext(Attempts);
  if (!store) throw new Error('BookingAttempts is required.');
  const scope = `cms.booking:${owner}:${showtime}`;
  const attempt = store.entries[scope];
  let missingContext = false;
  try {
    missingContext = !attempt && sessionStorage.getItem(scope) !== null;
  } catch {
    missingContext = !attempt;
  }
  return {
    attempt, missingContext,
    send: (request: Request, token: string, replay: boolean) => store.send(scope, request, token, replay),
  };
}

export function useBookingReceipt(owner: string, orderId: string) {
  const store = useContext(Attempts);
  return Object.entries(store?.entries ?? {}).some(([scope, attempt]) =>
    scope.startsWith(`cms.booking:${owner}:`) && attempt.result.kind === 'order'
      && String(attempt.result.order.id) === orderId && attempt.result.order.status === 'PENDING_PAYMENT');
}
