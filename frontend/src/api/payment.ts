import axios from 'axios';
import { bookingApi, validId } from './booking.ts';
import type { Order } from './booking.ts';

export type Outcome = 'SUCCESS' | 'FAILED';
export type Attempt = { id: string; status: Outcome | 'PROCESSING' };
export type PaymentOrder = Omit<Order, 'status'> & {
  status: Order['status'] | 'PAYMENT_PROCESSING';
  showtimeStart: string;
  latestPaymentAttempt: Attempt | null;
};
export type Ticket = { orderId: number | bigint; ticketCode: string; seatCodes: string[]; valid: boolean };
export const uuid = /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/;

export async function readPaymentOrder(id: string, token: string, signal: AbortSignal) {
  const { data } = await bookingApi.get<PaymentOrder>(orderPath(id), { ...authorized(token), signal });
  const attempt = data.latestPaymentAttempt;
  if (String(data.id) !== id || !['PENDING_PAYMENT', 'PAYMENT_PROCESSING', 'CONFIRMED', 'CANCELLED', 'EXPIRED'].includes(data.status)
      || !Number.isSafeInteger(data.totalAmount) || data.totalAmount < 1 || !Number.isFinite(Date.parse(data.expiresAt))
      || !Number.isFinite(Date.parse(data.showtimeStart))
      || (attempt !== null && (!attempt || !uuid.test(attempt.id) || !['PROCESSING', 'SUCCESS', 'FAILED'].includes(attempt.status)))) {
    throw new Error('Invalid payment order response.');
  }
  return data;
}

export async function readTicket(id: string, token: string, signal: AbortSignal) {
  const { data } = await bookingApi.get<Ticket>(orderPath(id) + '/ticket', { ...authorized(token), signal });
  if (String(data.orderId) !== id || typeof data.valid !== 'boolean' || !uuid.test(data.ticketCode)
      || !Array.isArray(data.seatCodes)) throw new Error('Invalid ticket response.');
  return data;
}

export async function sendPayment(id: string, token: string, key: string, outcome: Outcome): Promise<Attempt> {
  const { data, status } = await bookingApi.post<{ orderId: number | bigint; paymentAttemptId: string; status: Attempt['status'] }>(
    orderPath(id) + '/payments', { simulationOutcome: outcome },
    { headers: { ...authorized(token).headers, 'Idempotency-Key': key } },
  );
  if (String(data.orderId) !== id || !uuid.test(data.paymentAttemptId)
      || (status === 202 ? data.status !== 'PROCESSING' : status !== 200 || data.status !== outcome)) {
    throw new Error('Unverifiable payment response.');
  }
  return { id: data.paymentAttemptId, status: data.status };
}

export function paymentProblem(error: unknown) {
  const response = axios.isAxiosError(error) ? error.response : undefined;
  return response && response.data?.status === response.status ? response.data.code : undefined;
}

function orderPath(id: string) {
  if (!validId(id)) throw new Error('Invalid order ID.');
  return `/booking-orders/${id}`;
}

function authorized(token: string) {
  return { headers: { Authorization: `Bearer ${token}` } };
}
