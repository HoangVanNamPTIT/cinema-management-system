import { uuid } from '../api/payment.ts';
import type { Attempt, Outcome, PaymentOrder } from '../api/payment.ts';

export type Recovery = {
  key: string;
  outcome: Outcome;
  attemptId?: string;
  settled: boolean;
};

export function parseRecovery(raw: string | null): Recovery | 'lost' | null {
  if (raw === null) return null;
  try {
    const value = JSON.parse(raw);
    if (typeof value?.key === 'string' && uuid.test(value.key)
        && (value.outcome === 'SUCCESS' || value.outcome === 'FAILED')
        && (value.attemptId === undefined || (typeof value.attemptId === 'string' && uuid.test(value.attemptId)))
        && typeof value.settled === 'boolean') {
      return value;
    }
  } catch {
    // A corrupt record is evidence that this order may already have a payment request.
  }
  return 'lost';
}

export function matchingTerminal(recovery: Recovery, attempt: Attempt | null) {
  return !!attempt && attempt.status !== 'PROCESSING' && attempt.id === recovery.attemptId;
}

export function canStart(order: PaymentOrder, recovery: Recovery | 'lost' | null, fromReceipt: boolean, now: number) {
  if (order.status !== 'PENDING_PAYMENT'
      || now >= Math.min(Date.parse(order.expiresAt), Date.parse(order.showtimeStart))) return false;
  if (recovery === 'lost') return false;
  const latest = order.latestPaymentAttempt;
  if (recovery) return recovery.settled && matchingTerminal(recovery, latest) && latest?.status === 'FAILED';
  return fromReceipt && (latest === null || latest.status === 'FAILED');
}
