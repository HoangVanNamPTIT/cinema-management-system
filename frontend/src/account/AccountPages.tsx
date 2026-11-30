import { ActionLink } from '../ActionLink';
import { Button } from 'antd';
import { useCallback, useRef, useState } from 'react';
import { Link, useParams, useSearchParams } from 'react-router';
import { cancelOrder, readOrders, readProfile } from '../api/account';
import { validId } from '../api/booking';
import { paymentProblem, readPaymentOrder } from '../api/payment';
import type { PaymentOrder } from '../api/payment';
import { useSession } from '../auth/session';
import { useCatalogQuery } from '../catalog/useCatalogQuery';
import { ConfirmedTicket } from '../payment/PaymentPage';
import { parseRecovery } from '../payment/recovery';
import styles from '../booking/booking.module.css';

const statuses = {
  PENDING_PAYMENT: 'Pending payment', PAYMENT_PROCESSING: 'Payment processing',
  CONFIRMED: 'Confirmed', CANCELLED: 'Cancelled', EXPIRED: 'Expired',
};
const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });
const time = new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Ho_Chi_Minh', dateStyle: 'medium', timeStyle: 'short' });

export function ProfilePage() {
  const { session, setSession } = useSession();
  const load = useCallback((signal: AbortSignal) => readProfile(session!.user.id, session!.accessToken, signal), [session]);
  const { result, retry } = useCatalogQuery(load);
  const profile = result?.value;
  return (
    <section className={styles.panel}>
      <h1>Your profile</h1>
      {!result ? <p role="status">Loading profile…</p> : profile ? (
        <dl className={styles.prices}>
          <dt>Full name</dt><dd>{profile.fullName}</dd>
          <dt>Email</dt><dd>{profile.email}</dd>
          <dt>Phone</dt><dd>{profile.phoneNumber ?? 'Not provided'}</dd>
          <dt>Role</dt><dd>{profile.role === 'ADMIN' ? 'Administrator' : 'Customer'}</dd>
        </dl>
      ) : <p role="alert">Profile could not be loaded. <Button onClick={retry}>Try again</Button></p>}
      <p><Link to="/orders">Your orders</Link></p>
      <Button onClick={() => setSession(null)}>Sign out</Button>
    </section>
  );
}

export function OrdersPage() {
  const { session } = useSession();
  const [params, setParams] = useSearchParams();
  const requested = Number(params.get('page') ?? 0);
  const page = Number.isInteger(requested) && requested >= 0 && requested <= 2_147_483_647 ? requested : 0;
  const load = useCallback((signal: AbortSignal) => readOrders(session!.accessToken, page, signal), [session, page]);
  const { result, retry } = useCatalogQuery(load);
  return (
    <section className={styles.panel}>
      <h1>Your orders</h1>
      {!result ? <p role="status">Loading orders…</p> : result.value ? (
        <>
          {result.value.content.length === 0 ? <p>No orders on this page.</p> : (
            <ul className={styles.orders}>
              {result.value.content.map(order => (
                <li key={String(order.id)}>
                  <Link to={`/orders/${order.id}`}>{order.movieTitle} · Order {String(order.id)}</Link>
                  <p>{statuses[order.status]} · {order.roomName} · {order.seatCount} seats · {money.format(order.totalAmount)}</p>
                  <time dateTime={order.showtimeStart}>{time.format(new Date(order.showtimeStart))}</time>
                </li>
              ))}
            </ul>
          )}
          {(page > 0 || page + 1 < result.value.totalPages) && (
            <nav className={styles.orderPages} aria-label="Order pages">
              {page > 0 && <Button onClick={() => setParams({ page: String(page - 1) })}>Previous</Button>}
              <span>Page {page + 1}</span>
              {page + 1 < result.value.totalPages && <Button onClick={() => setParams({ page: String(page + 1) })}>Next</Button>}
            </nav>
          )}
        </>
      ) : <p role="alert">Orders could not be loaded. <Button onClick={retry}>Try again</Button></p>}
    </section>
  );
}

export function OrderPage() {
  const { orderId = '' } = useParams();
  const { session } = useSession();
  if (!validId(orderId) || !session) return <Missing />;
  return <OrderDetail key={`${session.user.id}:${orderId}`} id={orderId} token={session.accessToken} owner={session.user.id} />;
}

function Missing() {
  return <section className={styles.panel}><h1>Order not found</h1><Link to="/orders">Your orders</Link></section>;
}

function OrderDetail({ id, token, owner }: { id: string; token: string; owner: string }) {
  const load = useCallback((signal: AbortSignal) => readPaymentOrder(id, token, signal), [id, token]);
  const { result, retry } = useCatalogQuery(load);
  const [notice, setNotice] = useState('');
  const [confirming, setConfirming] = useState(false);
  const [sending, setSending] = useState(false);
  const busy = useRef(false);
  const order = result?.value;

  async function cancel() {
    if (busy.current || !order || !canCancel(order, owner)) return;
    busy.current = true;
    setSending(true);
    setConfirming(false);
    try {
      await cancelOrder(id, token);
      setNotice('');
    } catch {
      setNotice('Cancellation could not be confirmed. Check the updated order status.');
    } finally {
      busy.current = false;
      setSending(false);
      retry();
    }
  }

  if (result && !order && paymentProblem(result.error) === 'BK_ORDER_NOT_FOUND') return <Missing />;
  return (
    <section className={styles.panel}>
      <Link to="/orders">Your orders</Link>
      <h1>Order {id}</h1>
      {notice && <p role="alert">{notice}</p>}
      {!result ? <p role="status">Loading order…</p> : order ? (
        <>
          <p role="status">{statuses[order.status]}</p>
          <p>{order.movieTitle} · {order.roomName} · {order.seats.map(seat => seat.seatCode).join(', ')}</p>
          <p>Screening <time dateTime={order.showtimeStart}>{time.format(new Date(order.showtimeStart))}</time> Vietnam time</p>
          <p>Total {money.format(order.totalAmount)}</p>
          {order.latestPaymentAttempt && <p>Latest payment: {order.latestPaymentAttempt.status.toLowerCase()}</p>}
          {(order.status === 'PENDING_PAYMENT' || order.status === 'PAYMENT_PROCESSING') &&
            <p><ActionLink primary to={`/orders/${id}/payment`}>View payment status</ActionLink></p>}
          {order.status === 'CONFIRMED' && <ConfirmedTicket id={id} token={token} />}
          {canCancel(order, owner) && (confirming ? (
            <p><Button onClick={() => void cancel()} danger>Confirm cancellation</Button>{' '}
              <Button onClick={() => setConfirming(false)}>Keep order</Button></p>
          ) : <p><Button disabled={sending} onClick={() => setConfirming(true)} danger>Cancel order</Button></p>)}
        </>
      ) : <p role="alert">Order could not be loaded. <Button onClick={retry}>Try again</Button></p>}
    </section>
  );
}

function canCancel(order: PaymentOrder, owner: string) {
  if (order.status !== 'PENDING_PAYMENT' || order.latestPaymentAttempt?.status === 'PROCESSING'
      || order.latestPaymentAttempt?.status === 'SUCCESS'
      || Date.now() >= Math.min(Date.parse(order.expiresAt), Date.parse(order.showtimeStart))) return false;
  try {
    const recovery = parseRecovery(sessionStorage.getItem(`cms.payment:${owner}:${order.id}`));
    return recovery === null || (recovery !== 'lost' && recovery.settled);
  } catch {
    return false;
  }
}
