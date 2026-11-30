import { ActionLink } from '../ActionLink';
import { Button } from 'antd';
import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router';
import { validId } from '../api/booking';
import type { Order } from '../api/booking';
import { useSession } from '../auth/session';
import { useBookingAttempt } from './attempts';
import { useSeatLayout } from './useSeatLayout';
import styles from './booking.module.css';

const price = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });
const time = new Intl.DateTimeFormat('en-GB', {
  timeZone: 'Asia/Ho_Chi_Minh', dateStyle: 'medium', timeStyle: 'medium',
});
const statuses = { PENDING_PAYMENT: 'Pending payment', CONFIRMED: 'Confirmed', CANCELLED: 'Cancelled', EXPIRED: 'Expired' };

export function BookingPage() {
  const { showtimeId = '' } = useParams();
  const { session } = useSession();
  if (!session || !validId(showtimeId)) {
    return <section className={styles.panel}><h1>Showtime not found</h1><Link to="/movies">Browse movies</Link></section>;
  }
  return <SeatSelection key={`${session.user.id}:${showtimeId}`} id={showtimeId}
    owner={session.user.id} token={session.accessToken} />;
}

function SeatSelection({ id, owner, token }: { id: string; owner: string; token: string }) {
  const { attempt, missingContext, send } = useBookingAttempt(owner, id);
  const result = attempt?.result;
  const { layout, refreshing, failed, refresh } = useSeatLayout(id, token, result?.kind !== 'order');
  const layoutKey = layout ? `${layout.scheduleVersion}:${layout.ticketPrice}` : undefined;
  const [draft, setDraft] = useState<{ version?: string; seats: string[] }>({ seats: [] });
  const selected = draft.version === layoutKey ? draft.seats.filter(seatId =>
    layout?.seats.some(seat => String(seat.id) === seatId && seat.status === 'AVAILABLE')) : [];
  const pending = result?.kind === 'sending';
  const unresolved = result?.kind === 'unknown' || result?.kind === 'processing';
  const locked = pending || unresolved || missingContext;

  useEffect(() => {
    if (result?.kind === 'rejected') refresh.current();
  }, [result, refresh]);

  useEffect(() => {
    if (!layout) return;
    const available = new Set(layout.seats.filter(seat => seat.status === 'AVAILABLE').map(seat => String(seat.id)));
    setDraft(previous => {
      const seats = layout.bookingEligible && previous.version === layoutKey
        ? previous.seats.filter(id => available.has(id)) : [];
      return previous.version === layoutKey && seats.length === previous.seats.length
        ? previous : { version: layoutKey, seats };
    });
  }, [layout, layoutKey]);

  if (result?.kind === 'order') return <Receipt order={result.order} />;
  return (
    <section className={styles.panel}>
      <Link to="/movies">Browse movies</Link>
      <h1>Choose seats</h1>
      {missingContext && <p role="alert">A previous booking may still be processing. Check your orders before making another booking for this showtime.</p>}
      {pending && <p role="status">Submitting your booking…</p>}
      {result && result.kind !== 'sending' && <p role={result.kind === 'processing' ? 'status' : 'alert'}>{result.message}</p>}
      {attempt && unresolved && (
        <Button type="primary" onClick={() => send(attempt.request, token, true)}>
          Check booking request
        </Button>
      )}
      {refreshing && <p role="status">Refreshing seats…</p>}
      {failed && <p role="alert">Seat availability is unavailable. <Button onClick={() => refresh.current()}>Try again</Button></p>}
      {layout && (
        <>
          {!layout.bookingEligible && <p role="status">Booking is closed for this showtime.</p>}
          <ul className={styles.legend} aria-label="Seat states">
            {['Available', 'Selected', 'Held', 'Booked'].map(state => <li key={state} data-state={state}>{state}</li>)}
          </ul>
          <p className={styles.screen}>Screen</p>
          <div className={styles.scroll}>
            <div className={styles.seats} style={{ gridTemplateColumns: `repeat(${layout.columnCount}, minmax(2.75rem, 1fr))` }}>
              {layout.seats.map(seat => {
                const seatId = String(seat.id);
                const chosen = selected.includes(seatId);
                return (
                  <button type="button" key={seatId} className={styles.seat} aria-pressed={chosen}
                    aria-label={`${seat.seatCode}, ${seat.status.toLowerCase()}`}
                    data-status={seat.status} style={{ gridRow: seat.rowNumber, gridColumn: seat.columnNumber }}
                    disabled={locked || refreshing || !layout.bookingEligible || seat.status !== 'AVAILABLE' || (!chosen && selected.length === 6)}
                    onClick={() => setDraft({ version: layoutKey,
                      seats: chosen ? selected.filter(value => value !== seatId) : [...selected, seatId] })}>
                    {seat.seatCode}
                  </button>
                );
              })}
            </div>
          </div>
          <p aria-live="polite">{selected.length} of 6 seats selected
            {selected.length > 0 && <> · {layout.seats.filter(seat => selected.includes(String(seat.id))).map(seat => seat.seatCode).join(', ')}</>}
          </p>
          <dl className={styles.prices}>
            <dt>Price per seat</dt><dd>{price.format(layout.ticketPrice)}</dd>
            <dt>Estimated total</dt><dd>{price.format(layout.ticketPrice * selected.length)}</dd>
          </dl>
          <Button type="primary"
            disabled={locked || refreshing || !layout.bookingEligible || selected.length === 0}
            onClick={() => send({ key: crypto.randomUUID(), showtimeId: id,
              seats: [...selected].sort((a, b) => a.length - b.length || a.localeCompare(b)) }, token, false)}>
            Book selected seats
          </Button>
        </>
      )}
    </section>
  );
}

function Receipt({ order }: { order: Order }) {
  const [now, setNow] = useState(Date.now);
  useEffect(() => {
    if (order.status !== 'PENDING_PAYMENT') return;
    const timer = window.setInterval(() => setNow(Date.now()), 1000);
    return () => window.clearInterval(timer);
  }, [order.status]);
  const seconds = Math.max(0, Math.ceil((Date.parse(order.expiresAt) - now) / 1000));
  return (
    <section className={styles.panel}>
      <h1>Booking order</h1>
      <p>Order {String(order.id)} · {statuses[order.status]}</p>
      <p>{order.movieTitle} · {order.roomName} · {order.seats.map(seat => seat.seatCode).join(', ')}</p>
      <p>Total {price.format(order.totalAmount)}</p>
      {order.status === 'PENDING_PAYMENT' && (
        <p>Payment deadline <time dateTime={order.expiresAt}>{time.format(new Date(order.expiresAt))}</time> Vietnam time.
          {seconds > 0 ? ` ${Math.floor(seconds / 60)}m ${seconds % 60}s remaining.` : ' The deadline has passed.'}</p>
      )}
      <p><ActionLink primary to={`/orders/${order.id}/payment`}>{order.status === 'PENDING_PAYMENT' ? 'Continue to payment' : 'View payment status'}</ActionLink></p>
      <p><Link to={`/orders/${order.id}`}>Order details</Link></p>
      <Link to="/movies">Browse movies</Link>
    </section>
  );
}
