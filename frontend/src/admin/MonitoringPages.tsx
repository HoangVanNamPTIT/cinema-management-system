import { Button } from 'antd';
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

function MonitorList<T>({ title, columns, read, render }: {
  title: string;
  columns: string[];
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
      {result.value.content.length ? <div className={styles.tableScroll}>
        <table className={styles.table} aria-label={title}>
          <thead><tr>{columns.map(column => <th key={column} scope="col">{column}</th>)}</tr></thead>
          <tbody>{result.value.content.map(render)}</tbody>
        </table>
      </div> : <p>No records on this page.</p>}
      {(page > 0 || page + 1 < result.value.totalPages) && <nav className={styles.actions} aria-label={`${title} pages`}>
        <Button disabled={!page} onClick={() => change({ page: String(page - 1) })}>Previous</Button>
        <span>Page {page + 1}</span>
        <Button disabled={page + 1 >= result.value.totalPages} onClick={() => change({ page: String(page + 1) })}>Next</Button>
      </nav>}
    </> : <ReadError retry={retry} />}
  </>;
}

export function UsersAdmin() {
  return <MonitorList title="Users" columns={['Name', 'Email', 'Role', 'Registered']} read={adminUsers}
    render={user => <tr key={String(user.id)}>
      <th scope="row">{user.fullName}</th>
      <td>{user.email}</td>
      <td>{user.role === 'ADMIN' ? 'Administrator' : 'Customer'}</td>
      <td>{time(user.createdAt)}</td>
    </tr>} />;
}

export function OrdersAdmin() {
  return <MonitorList title="Orders" columns={['Order', 'Status', 'Seats', 'Total', 'Showtime']} read={adminOrders}
    render={order => <tr key={String(order.id)}>
      <th scope="row"><Link to={String(order.id)}>#{String(order.id)} · {order.movieTitle}</Link></th>
      <td><span className={styles.badge} data-status={order.status}>{status(order.status)}</span></td>
      <td>{order.seatCount}</td>
      <td>{money.format(order.totalAmount)}</td>
      <td>{order.roomName} · {time(order.showtimeStart)}</td>
    </tr>} />;
}

export function PaymentsAdmin() {
  return <MonitorList title="Payments" columns={['Order', 'Status', 'Amount', 'Accepted']} read={adminTransactions}
    render={payment => <tr key={payment.id}>
      <th scope="row"><Link to={payment.id}>Order #{String(payment.orderId)}</Link></th>
      <td><span className={styles.badge} data-status={payment.status}>{status(payment.status)}</span></td>
      <td>{money.format(payment.amount)}</td>
      <td>{time(payment.acceptedAt)}</td>
    </tr>} />;
}

function ReadError({ retry, message = 'This information could not be loaded.' }: { retry: () => void; message?: string }) {
  return <p role="alert">{message} <Button onClick={retry}>Refresh</Button></p>;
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
      <Button onClick={retry}>Refresh confirmed orders</Button>
      {result.value.length ? <ul className={styles.records}>{result.value.map(order => <li key={String(order.orderId)}>
        <Link to={`/admin/orders/${order.orderId}`}>Order #{String(order.orderId)}</Link>
        <span>User #{String(order.userId)} · {money.format(order.totalAmount)} · Confirmed {time(order.confirmedAt)}</span>
      </li>)}</ul> : <p>No confirmed orders.</p>}
    </> : <ReadError retry={retry} message={paymentProblem(result.error) === 'BK_SHOWTIME_NOT_ELIGIBLE'
      ? 'Confirmed orders are available once cancellation is established.' : undefined} />}
  </>;
}
