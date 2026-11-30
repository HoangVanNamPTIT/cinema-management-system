import { useCallback } from 'react';
import type { ReactNode } from 'react';
import { Link, useParams, useSearchParams } from 'react-router';
import { adminOrder, adminOrders, adminTransaction, adminTransactions, adminUsers, confirmedOrders } from '../api/adminMonitoring';
import type { Transaction } from '../api/adminMonitoring';
import { validId } from '../api/booking';
import { paymentProblem, uuid } from '../api/payment';
import { useCatalogQuery } from '../catalog/useCatalogQuery';
import { useAdminToken } from './catalogControls';
import styles from './admin.module.css';

const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });
const local = new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Ho_Chi_Minh', dateStyle: 'medium', timeStyle: 'short' });
const time = (value: string | null) => value ? local.format(new Date(value)) : '—';
const status = (value: string) => value.toLowerCase().replaceAll('_', ' ');

function MonitorList<T>({ title, read, render }: {
  title: string;
  read: (token: string, page: number, signal: AbortSignal) => Promise<{ content: T[]; totalPages: number | bigint }>;
  render: (item: T) => ReactNode;
}) {
  const token = useAdminToken();
  const [params, change] = useSearchParams();
  const requested = Number(params.get('page') ?? 0);
  const page = Number.isInteger(requested) && requested >= 0 && requested <= 2_147_483_647 ? requested : 0;
  const load = useCallback((signal: AbortSignal) => read(token, page, signal), [read, token, page]);
  const { result, retry } = useCatalogQuery(load);
  return <>
    <h1>{title}</h1>
    {!result ? <p role="status">Loading…</p> : result.value ? <>
      {result.value.content.length ? <ul className={styles.records}>{result.value.content.map(render)}</ul> : <p>No records on this page.</p>}
      {(page > 0 || page + 1 < result.value.totalPages) && <nav className={styles.actions} aria-label={`${title} pages`}>
        <button disabled={!page} onClick={() => change({ page: String(page - 1) })}>Previous</button>
        <span>Page {page + 1}</span>
        <button disabled={page + 1 >= result.value.totalPages} onClick={() => change({ page: String(page + 1) })}>Next</button>
      </nav>}
    </> : <ReadError retry={retry} />}
  </>;
}

export function UsersAdmin() {
  return <MonitorList title="Users" read={adminUsers} render={user => <li key={String(user.id)}>
    <strong>{user.fullName}</strong>
    <span>{user.email} · {user.role === 'ADMIN' ? 'Administrator' : 'Customer'} · User #{String(user.id)}</span>
    <span>Registered {time(user.createdAt)}</span>
  </li>} />;
}

export function OrdersAdmin() {
  return <MonitorList title="Orders" read={adminOrders} render={order => <li key={String(order.id)}>
    <Link to={String(order.id)}>Order #{String(order.id)} · {order.movieTitle}</Link>
    <span>{status(order.status)} · User #{String(order.userId)} · {order.seatCount} seats · {money.format(order.totalAmount)}</span>
    <span>{order.roomName} · {time(order.showtimeStart)}</span>
  </li>} />;
}

export function PaymentsAdmin() {
  return <MonitorList title="Payments" read={adminTransactions} render={payment => <li key={payment.id}>
    <Link to={payment.id}>{payment.id}</Link>
    <span>Order #{String(payment.orderId)} · {status(payment.status)} · {money.format(payment.amount)}</span>
    <span>Accepted {time(payment.acceptedAt)}</span>
  </li>} />;
}

function ReadError({ retry, message = 'This information could not be loaded.' }: { retry: () => void; message?: string }) {
  return <p role="alert">{message} <button onClick={retry}>Refresh</button></p>;
}

export function OrderAdminDetail() {
  const { orderId = '' } = useParams();
  return <Detail title={`Order #${orderId}`} back="/admin/orders" id={orderId} valid={validId(orderId)}
    read={adminOrder} render={order => {
      const attempt = order.latestPaymentAttempt;
      return <>
        <p>{order.movieTitle} · {order.roomName} · {status(order.status)}</p>
        <p>User #{String(order.userId)} · Showtime #{String(order.showtimeId)} · {time(order.showtimeStart)} Vietnam time</p>
        <p>{order.seats.map(seat => seat.seatCode).join(', ')} · {money.format(order.totalAmount)}</p>
        {order.cancellationReason && <p>Cancellation reason {status(order.cancellationReason)}</p>}
        <h2>Latest payment attempt</h2>
        {attempt ? <p>{attempt.id} · {status(attempt.status)}
          {attempt.paymentTransactionId && <> · <Link to={`/admin/payments/${attempt.paymentTransactionId}`}>View transaction</Link></>}</p>
          : <p>No payment attempt recorded.</p>}
        <h2>Ticket</h2>
        {order.ticket ? <p>{order.ticket.valid ? 'Valid ticket' : 'Ticket is not valid'} · {order.ticket.ticketCode}</p>
          : <p>No ticket issued.</p>}
      </>;
    }} />;
}

export function PaymentAdminDetail() {
  const { transactionId = '' } = useParams();
  return <Detail title="Payment transaction" back="/admin/payments" id={transactionId} valid={uuid.test(transactionId)}
    read={adminTransaction} render={(entry: Transaction) => <>
      <p>{entry.id}</p>
      <p>{status(entry.status)} · {money.format(entry.amount)}</p>
      <p><Link to={`/admin/orders/${entry.orderId}`}>Order #{String(entry.orderId)}</Link> · User #{String(entry.userId)}</p>
      <p>Attempt {entry.paymentAttemptId} · Simulated outcome {status(entry.simulationOutcome)}</p>
      <p>Booking accepted {time(entry.bookingAcceptedAt)} · Payment accepted {time(entry.acceptedAt)} Vietnam time</p>
      <p>Completed {time(entry.completedAt)}</p>
    </>} />;
}

function Detail<T>({ title, back, id, valid, read, render }: {
  title: string; back: string; id: string; valid: boolean;
  read: (token: string, id: string, signal: AbortSignal) => Promise<T>;
  render: (value: T) => ReactNode;
}) {
  const token = useAdminToken();
  const load = useCallback((signal: AbortSignal) => valid ? read(token, id, signal) : Promise.reject(new Error('Invalid ID')),
    [valid, read, token, id]);
  const { result, retry } = useCatalogQuery(load);
  return <>
    <Link to={back}>Back to list</Link>
    <h1>{valid ? title : 'Record not found'}</h1>
    {!valid ? null : !result ? <p role="status">Loading…</p> : result.value ? render(result.value) : <ReadError retry={retry} />}
  </>;
}

export function ConfirmedOrdersAdmin() {
  const { showtimeId = '' } = useParams();
  const token = useAdminToken();
  const valid = validId(showtimeId);
  const load = useCallback((signal: AbortSignal) => valid ? confirmedOrders(token, showtimeId, signal)
    : Promise.reject(new Error('Invalid ID')), [valid, token, showtimeId]);
  const { result, retry } = useCatalogQuery(load);
  return <>
    <Link to="/admin/showtimes">Back to showtimes</Link>
    <h1>Confirmed orders</h1>
    {valid && <p>Showtime #{showtimeId}</p>}
    {!valid ? <p>Showtime not found.</p> : !result ? <p role="status">Loading…</p> : result.value ? <>
      <button onClick={retry}>Refresh confirmed orders</button>
      {result.value.length ? <ul className={styles.records}>{result.value.map(order => <li key={String(order.orderId)}>
        <Link to={`/admin/orders/${order.orderId}`}>Order #{String(order.orderId)}</Link>
        <span>User #{String(order.userId)} · {money.format(order.totalAmount)} · Confirmed {time(order.confirmedAt)}</span>
      </li>)}</ul> : <p>No confirmed orders.</p>}
    </> : <ReadError retry={retry} message={paymentProblem(result.error) === 'BK_SHOWTIME_NOT_ELIGIBLE'
      ? 'Confirmed orders are available once cancellation is established.' : undefined} />}
  </>;
}
