import { readAdmin } from './adminCatalog';
import type { Summary } from './account';
import type { PaymentOrder, Ticket } from './payment';

type Id = number | bigint;
type Page<T> = { content: T[]; totalPages: number | bigint };
export type User = { id: Id; fullName: string; email: string; role: 'ADMIN' | 'CUSTOMER'; createdAt: string };
export type AdminOrder = Summary & { userId: Id };
export type OrderDetail = Omit<PaymentOrder, 'latestPaymentAttempt'> & {
  userId: Id; ticket: Ticket | null; cancellationReason: string | null;
  latestPaymentAttempt: (NonNullable<PaymentOrder['latestPaymentAttempt']> & { paymentTransactionId: string | null }) | null;
};
export type Transaction = {
  id: string; orderId: Id; userId: Id; amount: number; status: 'PENDING' | 'SUCCESS' | 'FAILED';
  acceptedAt: string; completedAt: string | null; paymentAttemptId: string;
  simulationOutcome: 'SUCCESS' | 'FAILED'; bookingAcceptedAt: string;
};
export type ConfirmedOrder = { orderId: Id; userId: Id; showtimeId: Id; totalAmount: number; confirmedAt: string };

export const adminUsers = (token: string, page: number, signal: AbortSignal) =>
  readAdmin<Page<User>>('users', token, signal, { page });
export const adminOrders = (token: string, page: number, signal: AbortSignal) =>
  readAdmin<Page<AdminOrder>>('booking-orders', token, signal, { page });
export const adminTransactions = (token: string, page: number, signal: AbortSignal) =>
  readAdmin<Page<Transaction>>('payment-transactions', token, signal, { page });
export const adminOrder = (token: string, id: string, signal: AbortSignal) =>
  readAdmin<OrderDetail>(`booking-orders/${id}`, token, signal);
export const adminTransaction = (token: string, id: string, signal: AbortSignal) =>
  readAdmin<Transaction>(`payment-transactions/${id}`, token, signal);
export const confirmedOrders = (token: string, id: string, signal: AbortSignal) =>
  readAdmin<ConfirmedOrder[]>(`showtimes/${id}/confirmed-orders`, token, signal);
