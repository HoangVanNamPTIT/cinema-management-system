import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router';
import { validId } from '../api/booking';
import { readTicket } from '../api/payment';
import type { Outcome } from '../api/payment';
import { useSession } from '../auth/session';
import { useBookingReceipt } from '../booking/attempts';
import styles from '../booking/booking.module.css';
import { useCatalogQuery } from '../catalog/useCatalogQuery';
import { canStart } from './recovery';
import { usePayment } from './usePayment';

const vnd = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });
const vietnamTime = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Asia/Ho_Chi_Minh', dateStyle: 'medium', timeStyle: 'medium',
});

export function PaymentPage() {
  const { orderId = '' } = useParams();
  const { session } = useSession();
  if (!session || !validId(orderId)) return <section className={styles.panel}><h1>Order not found</h1></section>;
  return <Payment key={`${session.user.id}:${orderId}`} id={orderId} owner={session.user.id} token={session.accessToken} />;
}

function Payment({ id, owner, token }: { id: string; owner: string; token: string }) {
  const receipt = useBookingReceipt(owner, id);
  const { order, recovery, checking, sending, readError, notice, submit, check } = usePayment(id, owner, token, receipt);
  const [outcome, setOutcome] = useState<Outcome>('SUCCESS');
  const [now, setNow] = useState(Date.now);
  const pendingPayment = order?.status === 'PENDING_PAYMENT';
  useEffect(() => {
    if (!pendingPayment) return;
    const timer = window.setInterval(() => setNow(Date.now()), 1000);
    return () => window.clearInterval(timer);
  }, [pendingPayment]);

  const latest = order?.latestPaymentAttempt;
  const confirmed = !readError && order?.status === 'CONFIRMED' && latest?.status === 'SUCCESS';
  const terminalOrder = confirmed || order?.status === 'EXPIRED' || order?.status === 'CANCELLED';
  const processing = order?.status === 'PAYMENT_PROCESSING' || latest?.status === 'PROCESSING';
  const unresolved = recovery === 'lost' || !!recovery && !recovery.settled;
  const start = !!order && !readError && !sending && canStart(order, recovery, receipt, now);
  const failure = !readError && latest?.status === 'FAILED' && !unresolved;
  const readyToReplay = !terminalOrder && !!order && !sending && !!recovery
    && recovery !== 'lost' && !recovery.settled;
  const deadline = order ? Math.min(Date.parse(order.showtimeStart), Date.parse(order.expiresAt)) : 0;
  const seconds = Math.max(0, Math.ceil((deadline - now) / 1000));

  return (
    <section className={styles.panel}>
      <h1>Payment</h1>
      <p>Order {id}</p>
      {order && !readError && (
        <>
          <p>{order.movieTitle} · {order.roomName}</p>
          <p>Order total {vnd.format(order.totalAmount)}</p>
          {pendingPayment && <p>Payment deadline <time dateTime={new Date(deadline).toISOString()}>
            {vietnamTime.format(deadline)}</time> Vietnam time.
            {seconds > 0 ? ` ${Math.floor(seconds / 60)}m ${seconds % 60}s remaining.` : ' The deadline has passed.'}</p>}
        </>
      )}
      {sending && <p role="status">Submitting payment…</p>}
      {checking && <p role="status">Checking the order…</p>}
      {readError && <p role="alert">{readError}</p>}
      {notice && !terminalOrder && <p role="alert">{notice}</p>}
      {!readError && processing && <p role="status">Payment is processing.</p>}
      {!readError && failure && <p role="status">Payment failed.</p>}
      {!readError && order?.status === 'EXPIRED' && <p role="status">Order expired.</p>}
      {!readError && order?.status === 'CANCELLED' && <p role="status">Order cancelled.</p>}
      {!terminalOrder && !processing && !sending && (unresolved || !receipt && recovery === null && pendingPayment) && (
        <p role="status">The latest payment request could not be verified. Check the order before making another payment.</p>
      )}
      {confirmed && <ConfirmedTicket id={id} token={token} />}
      {start && (
        <form onSubmit={event => { event.preventDefault(); void submit(outcome); }}>
          <label htmlFor="payment-outcome">Simulation outcome</label>{' '}
          <select id="payment-outcome" value={outcome} onChange={event => setOutcome(event.target.value === 'FAILED' ? 'FAILED' : 'SUCCESS')}>
            <option value="SUCCESS">Success</option>
            <option value="FAILED">Failure</option>
          </select>{' '}
          <button className={styles.primary} type="submit">{failure ? 'Retry payment' : 'Start payment'}</button>
        </form>
      )}
      <p>
        {!terminalOrder && <button type="button" onClick={check} disabled={checking || sending}>Check order status</button>}
        {readyToReplay && <> <button type="button" onClick={() => void submit()}>Retry same request</button></>}
      </p>
      <Link to="/movies">Browse movies</Link>
    </section>
  );
}

export function ConfirmedTicket({ id, token }: { id: string; token: string }) {
  const load = useCallback((signal: AbortSignal) => readTicket(id, token, signal), [id, token]);
  const { result, retry } = useCatalogQuery(load);
  return (
    <section className={styles.ticket} aria-labelledby="payment-confirmed">
      <h2 id="payment-confirmed">Order confirmed</h2>
      {!result ? <p role="status">Checking ticket…</p> : result.value ? (
        <dl className={styles.prices}>
          <dt>Status</dt><dd>{result.value.valid ? 'Valid ticket' : 'Ticket is not valid'}</dd>
          <dt>Ticket code</dt><dd>{result.value.ticketCode}</dd>
          <dt>Seats</dt><dd>{result.value.seatCodes.join(', ')}</dd>
        </dl>
      ) : <p role="alert">Ticket status could not be verified. <button onClick={retry}>Check ticket again</button></p>}
    </section>
  );
}
