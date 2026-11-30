import { ActionLink } from '../ActionLink';
import { Button } from 'antd';
import { useCallback, useEffect, useRef, useState } from 'react';
import { readAdminMovies, readRooms } from '../api/adminCatalog';
import { mutateShowtime, readShowtimes, showtimeFailure } from '../api/adminShowtimes';
import type { Action, Filters, Schedule, Showtime } from '../api/adminShowtimes';
import { useSession } from '../auth/session';
import { useCatalogQuery } from '../catalog/useCatalogQuery';
import styles from './admin.module.css';

type Pending = { action: Action; id?: string; version?: string; schedule?: Schedule };
const local = new Intl.DateTimeFormat('sv-SE', {
  timeZone: 'Asia/Ho_Chi_Minh', dateStyle: 'short', timeStyle: 'medium',
});
const vnd = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });
const states = { DRAFT: 'Draft', PUBLISHED: 'Published', CANCELLED: 'Cancelled' };
const guards = { NONE: '', BOOKING_IN_PROGRESS: 'Booking in progress', UPDATE_IN_PROGRESS: 'Update in progress',
  CANCEL_IN_PROGRESS: 'Cancellation in progress' };
const localInput = (time: string) => local.format(new Date(time)).replace(' ', 'T');
const exactUtc = (time: string) => time.replace(/(?:\.(\d+))?Z$/, (_match, fraction = '') => '.' + fraction.padEnd(6, '0') + 'Z');

function matches(row: Showtime, schedule?: Schedule) {
  return !!schedule && String(row.movieId) === schedule.movieId && String(row.roomId) === schedule.roomId
    && row.ticketPrice === schedule.ticketPrice && exactUtc(row.startTime) === exactUtc(schedule.startTime);
}

function observed(request: Pending, row: Showtime) {
  if (row.coordinationStatus !== 'NONE') return false;
  if (request.action === 'create') return row.status !== 'CANCELLED' && matches(row, request.schedule);
  if (String(row.id) !== request.id) return false;
  if (request.action === 'publish') return row.status === 'PUBLISHED';
  if (request.action === 'cancel') return row.status === 'CANCELLED';
  return request.version !== undefined && BigInt(row.scheduleVersion) > BigInt(request.version)
    && row.status !== 'CANCELLED' && matches(row, request.schedule);
}

export function ShowtimesAdmin() {
  const { session } = useSession();
  return <AdminSchedule key={session!.user.id} owner={session!.user.id} token={session!.accessToken} />;
}

function AdminSchedule({ owner, token }: { owner: string; token: string }) {
  const [filters, setFilters] = useState<Filters>({ page: 0 });
  const load = useCallback((signal: AbortSignal) => readShowtimes(token, filters, signal), [token, filters]);
  const { result, retry } = useCatalogQuery(load);
  const loadReferences = useCallback(async (signal: AbortSignal) => {
    const [first, rooms] = await Promise.all([readAdminMovies(token, '', 0, signal), readRooms(token, signal)]);
    const movies = [...first.content];
    for (let page = 1; page < first.totalPages; page++) {
      movies.push(...(await readAdminMovies(token, '', page, signal)).content);
    }
    return { movies, rooms };
  }, [token]);
  const references = useCatalogQuery(loadReferences);
  const [editing, setEditing] = useState<Showtime | 'new'>();
  const [confirm, setConfirm] = useState<{ row: Showtime; action: 'publish' | 'cancel' }>();
  const storage = `cms.admin.showtime:${owner}`;
  const [pending, setPending] = useState<Pending | undefined>(() => {
    try { return JSON.parse(sessionStorage.getItem(storage) ?? 'null') ?? undefined; }
    catch { return undefined; }
  });
  const [message, setMessage] = useState(pending ? 'A previous response was uncertain. Refresh the schedule to check its state.' : '');
  const [error, setError] = useState(false);
  const [sending, setSending] = useState(false);
  const busy = useRef(false);

  useEffect(() => {
    if (busy.current || !pending || !result?.value?.content.some(row => observed(pending, row))) return;
    sessionStorage.removeItem(storage);
    setPending(undefined);
    setMessage('The requested schedule state is visible in Cinema.');
    setError(false);
  }, [result, pending, storage]);

  async function send(action: Action, row?: Showtime, schedule?: Schedule) {
    if (busy.current || pending) return;
    const request = { action, id: row && String(row.id), version: row && String(row.scheduleVersion), schedule };
    try { sessionStorage.setItem(storage, JSON.stringify(request)); }
    catch { setMessage('The request could not be tracked in this tab.'); setError(true); return; }
    busy.current = true;
    setSending(true);
    setError(false);
    setMessage('');
    try {
      const state = await mutateShowtime(token, action, request.id, schedule);
      if (state === 'pending') {
        setPending(request);
        setMessage('Cinema accepted the operation. Refresh the schedule to check its state.');
      } else {
        sessionStorage.removeItem(storage);
        setMessage({ create: 'Draft created.', publish: 'Showtime published.', update: 'Showtime updated.', cancel: 'Showtime cancelled.' }[action]);
      }
      setEditing(undefined);
      setConfirm(undefined);
    } catch (failure) {
      const rejected = showtimeFailure(failure);
      if (rejected) sessionStorage.removeItem(storage);
      else {
        setPending(request);
        setEditing(undefined);
        setConfirm(undefined);
      }
      setError(true);
      setMessage(rejected ?? 'The outcome is unknown. Refresh the schedule before making another change.');
    } finally {
      busy.current = false;
      setSending(false);
      retry();
    }
  }

  const locked = sending || !!pending;
  return <>
    <h1>Showtimes</h1>
    {message && <p role={error ? 'alert' : 'status'}>{message}</p>}
    {pending && <p>Check the relevant movie and screening date. A missing row or unchanged version does not confirm the outcome.</p>}
    <form className={styles.actions} onSubmit={event => {
      event.preventDefault();
      const values = new FormData(event.currentTarget);
      setFilters({ page: 0, movieId: String(values.get('movie') || '') || undefined,
        status: String(values.get('status') || '') || undefined, date: String(values.get('date') || '') || undefined });
    }}>
      <label>Movie filter <select name="movie"><option value="">All movies</option>
        {references.result?.value?.movies.map(movie => <option key={String(movie.id)} value={String(movie.id)}>{movie.title}</option>)}
      </select></label>
      <label>Screening date (Vietnam) <input type="date" name="date" /></label>
      <label>Status <select name="status"><option value="">All statuses</option>
        {Object.entries(states).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
      </select></label>
      <Button htmlType="submit" type="primary">Filter showtimes</Button>
      <Button onClick={retry}>Refresh schedule</Button>
    </form>
    <p><Button type="primary" disabled={locked || !references.result?.value} onClick={() => { setConfirm(undefined); setEditing('new'); }}>Add showtime</Button></p>
    {references.result?.error !== undefined && <p role="alert">Movies or rooms could not be loaded. <Button onClick={references.retry}>Try again</Button></p>}
    {editing && references.result?.value && <ScheduleForm key={editing === 'new' ? 'new' : String(editing.id)}
      row={editing === 'new' ? undefined : editing} {...references.result.value} locked={locked}
      close={() => setEditing(undefined)} save={schedule => void send(editing === 'new' ? 'create' : 'update',
        editing === 'new' ? undefined : editing, schedule)} />}
    {!result ? <p role="status">Loading showtimes…</p> : result.value ? <>
      {result.value.content.length === 0 ? <p>No showtimes found.</p> : <ul className={styles.records}>
        {result.value.content.map(row => {
          const id = String(row.id);
          const eligible = !locked && row.coordinationStatus === 'NONE' && row.status !== 'CANCELLED'
            && Date.parse(row.startTime) > Date.now();
          return <li key={id}>
            <strong>{row.movieTitle} · {row.roomName} · #{id}</strong>
            <span>{local.format(new Date(row.startTime))} – {local.format(new Date(row.endTime))} · {vnd.format(row.ticketPrice)}</span>
            <span>{states[row.status]} · Version {String(row.scheduleVersion)}{guards[row.coordinationStatus] ? ` · ${guards[row.coordinationStatus]}` : ''}</span>
            {(row.status === 'CANCELLED' || row.coordinationStatus === 'CANCEL_IN_PROGRESS') &&
              <ActionLink to={`/admin/showtimes/${id}/confirmed-orders`}>Confirmed orders</ActionLink>}
            {row.status !== 'CANCELLED' && <div className={styles.actions}>
              {import.meta.env.VITE_DEMO_SHOWTIME_UPDATE !== 'disabled' && <Button disabled={!eligible || !references.result?.value} onClick={() => { setConfirm(undefined); setEditing(row); }}>Edit</Button>}
              {row.status === 'DRAFT' && <Button disabled={!eligible} onClick={() => { setEditing(undefined); setConfirm({ row, action: 'publish' }); }}>Publish</Button>}
              <Button disabled={!eligible} onClick={() => { setEditing(undefined); setConfirm({ row, action: 'cancel' }); }} danger>Cancel showtime</Button>
            </div>}
            {confirm?.row.id === row.id && <div className={styles.actions}>
              {confirm.action === 'cancel' && <p>Cancellation closes booking for this showtime.</p>}
              <Button type="primary" danger={confirm.action === 'cancel'} disabled={!eligible} onClick={() => void send(confirm.action, row)}>Confirm {confirm.action}</Button>
              <Button onClick={() => setConfirm(undefined)}>Go back</Button>
            </div>}
          </li>;
        })}
      </ul>}
      {(filters.page > 0 || filters.page + 1 < result.value.totalPages) && <nav className={styles.actions} aria-label="Showtime pages">
        <Button disabled={!filters.page} onClick={() => setFilters({ ...filters, page: filters.page - 1 })}>Previous</Button>
        <span>Page {filters.page + 1}</span>
        <Button disabled={filters.page + 1 >= result.value.totalPages} onClick={() => setFilters({ ...filters, page: filters.page + 1 })}>Next</Button>
      </nav>}
    </> : <p role="alert">Showtimes could not be loaded. <Button onClick={retry}>Try again</Button></p>}
  </>;
}

function ScheduleForm({ row, movies, rooms, locked, close, save }: {
  row?: Showtime; movies: Awaited<ReturnType<typeof readAdminMovies>>['content'];
  rooms: Awaited<ReturnType<typeof readRooms>>; locked: boolean; close: () => void; save: (schedule: Schedule) => void;
}) {
  const original = row ? localInput(row.startTime) : '';
  return <form className={styles.form} onSubmit={event => {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const value = String(data.get('start'));
    const normalized = value.length === 16 ? value + ':00' : value;
    const startTime = row && normalized === original ? row.startTime : new Date(normalized + '+07:00').toISOString();
    save({ movieId: String(data.get('movieId')), roomId: String(data.get('roomId')), startTime,
      ticketPrice: Number(data.get('ticketPrice')) });
  }}>
    <fieldset disabled={locked}>
      <legend>{row ? 'Edit showtime' : 'New showtime'}</legend>
      <label>Movie <select name="movieId" required defaultValue={row ? String(row.movieId) : ''}>
        <option value="">Select a movie</option>
        {movies.filter(movie => movie.isVisible || movie.id === row?.movieId).map(movie =>
          <option key={String(movie.id)} value={String(movie.id)}>{movie.title}</option>)}
      </select></label>
      <label>Room <select name="roomId" required defaultValue={row ? String(row.roomId) : ''}>
        <option value="">Select a room</option>
        {rooms.map(room => <option key={String(room.id)} value={String(room.id)}>{room.name}</option>)}
      </select></label>
      <label>Start time (Vietnam) <input name="start" type="datetime-local" step="1" required defaultValue={original} /></label>
      <label>Ticket price (VND) <input name="ticketPrice" type="number" min="1" max="10000000" required defaultValue={row?.ticketPrice} /></label>
      <div className={styles.actions}><Button type="primary" htmlType="submit">{row ? 'Save showtime' : 'Create draft'}</Button>
        <Button onClick={close}>Close form</Button></div>
    </fieldset>
  </form>;
}
