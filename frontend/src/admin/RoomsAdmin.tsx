import { Button } from 'antd';
import { useCallback, useState } from 'react';
import { readRoomLayout, readRooms, writeCatalog } from '../api/adminCatalog';
import type { Room } from '../api/adminCatalog';
import { useCatalogQuery } from '../catalog/useCatalogQuery';
import { CatalogFeedback, useAdminToken, useCatalogWrite } from './catalogControls';
import styles from './admin.module.css';

export function RoomsAdmin() {
  const token = useAdminToken();
  const load = useCallback((signal: AbortSignal) => readRooms(token, signal), [token]);
  const { result, retry } = useCatalogQuery(load);
  const [editing, setEditing] = useState<Room>();
  const [layoutId, setLayoutId] = useState<string>();
  const writer = useCatalogWrite();
  return <>
    <h1>Rooms</h1>
    <CatalogFeedback {...writer} />
    <form className={styles.form} key={String(editing?.id ?? '')} onSubmit={event => {
      event.preventDefault();
      const form = event.currentTarget;
      const values = new FormData(form);
      const name = String(values.get('name')).trim();
      if (!name) return;
      const rowCount = editing?.rowCount ?? Number(values.get('rows'));
      const columnCount = editing?.columnCount ?? Number(values.get('columns'));
      if (rowCount * columnCount > 500) {
        const field = form.elements.namedItem('columns') as HTMLInputElement;
        field.setCustomValidity('A room can have at most 500 seats.');
        field.reportValidity();
        return;
      }
      void writer.save(() => writeCatalog(token, editing ? 'put' : 'post', editing ? `rooms/${editing.id}` : 'rooms',
        { name, rowCount, columnCount }), editing ? 'Room renamed.' : 'Room created.', () => {
        form.reset();
        setEditing(undefined);
        setLayoutId(undefined);
        retry();
      });
    }}>
      <fieldset disabled={writer.pending} onInput={event => {
        const columns = event.currentTarget.form?.elements.namedItem('columns') as HTMLInputElement | null;
        columns?.setCustomValidity('');
      }}>
        <legend>{editing ? 'Rename room' : 'Add room'}</legend>
        <label>Room name <input name="name" required maxLength={100} defaultValue={editing?.name} /></label>
        {editing ? <p>{editing.rowCount} rows × {editing.columnCount} columns. Layout is read-only.</p> : <>
          <label>Rows <input name="rows" required type="number" min="1" max="26" /></label>
          <label>Columns <input name="columns" required type="number" min="1" max="30" /></label>
        </>}
        <div className={styles.actions}><Button type="primary" htmlType="submit">{editing ? 'Save room name' : 'Create room'}</Button>
          {editing && <Button onClick={() => setEditing(undefined)}>Cancel rename</Button>}</div>
      </fieldset>
    </form>
    {!result ? <p role="status">Loading rooms…</p> : result.value ? (
      result.value.length ? <ul className={styles.records}>{result.value.map(room => (
        <li key={String(room.id)}>
          <span>{room.name} · {room.totalSeats} seats</span>
          <div className={styles.actions}>
            <Button disabled={writer.pending} aria-label={`Rename ${room.name}`} onClick={() => setEditing(room)}>Rename</Button>
            <Button aria-expanded={layoutId === String(room.id)} aria-label={`View seats for ${room.name}`}
              onClick={() => setLayoutId(layoutId === String(room.id) ? undefined : String(room.id))}>View seats</Button>
          </div>
          {layoutId === String(room.id) && <RoomLayout room={room} token={token} />}
        </li>
      ))}</ul> : <p>No rooms found.</p>
    ) : <p role="alert">Rooms could not be loaded. <Button onClick={retry}>Try again</Button></p>}
  </>;
}

function RoomLayout({ room, token }: { room: Room; token: string }) {
  const id = String(room.id);
  const load = useCallback((signal: AbortSignal) => readRoomLayout(token, id, signal), [token, id]);
  const { result, retry } = useCatalogQuery(load);
  return !result ? <p role="status">Loading seats…</p> : result.value ? (
    <div className={styles.layout} aria-label={`Seat layout for ${room.name}`}>
      <ul style={{ gridTemplateColumns: `repeat(${result.value.columnCount}, minmax(2.5rem, 1fr))` }}>
        {result.value.seats.map(seat => <li key={String(seat.id)} style={{ gridRow: seat.rowNumber, gridColumn: seat.columnNumber }}>{seat.seatCode}</li>)}
      </ul>
    </div>
  ) : <p role="alert">Seats could not be loaded. <Button onClick={retry}>Try again</Button></p>;
}
