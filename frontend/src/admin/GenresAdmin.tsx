import { Button } from 'antd';
import { useCallback, useState } from 'react';
import { readGenres, writeCatalog } from '../api/adminCatalog';
import type { Genre } from '../api/adminCatalog';
import { useCatalogQuery } from '../catalog/useCatalogQuery';
import { CatalogFeedback, useAdminToken, useCatalogWrite } from './catalogControls';
import styles from './admin.module.css';

export function GenresAdmin() {
  const token = useAdminToken();
  const load = useCallback((signal: AbortSignal) => readGenres(token, signal), [token]);
  const { result, retry } = useCatalogQuery(load);
  const [editing, setEditing] = useState<Genre>();
  const [deleting, setDeleting] = useState<Genre>();
  const writer = useCatalogWrite();
  const done = () => { setEditing(undefined); setDeleting(undefined); retry(); };
  return <>
    <h1>Genres</h1>
    <CatalogFeedback {...writer} />
    <form className={styles.actions} key={String(editing?.id ?? '')} onSubmit={event => {
      event.preventDefault();
      const form = event.currentTarget;
      const name = String(new FormData(form).get('name')).trim();
      if (!name) return;
      void writer.save(() => writeCatalog(token, editing ? 'put' : 'post', editing ? `genres/${editing.id}` : 'genres', { name }),
        editing ? 'Genre saved.' : 'Genre created.', () => { form.reset(); done(); });
    }}>
      <label>Genre name <input name="name" maxLength={100} required defaultValue={editing?.name} /></label>
      <Button disabled={writer.pending} type="primary" htmlType="submit">{editing ? 'Save genre' : 'Add genre'}</Button>
      {editing && <Button onClick={() => setEditing(undefined)}>Cancel edit</Button>}
    </form>
    {!result ? <p role="status">Loading genres…</p> : result.value ? (
      result.value.length ? <ul className={styles.records}>{result.value.map(genre => (
        <li key={String(genre.id)}>
          <span>{genre.name}</span>
          <div className={styles.actions}>
            <Button disabled={writer.pending} aria-label={`Rename ${genre.name}`} onClick={() => { setEditing(genre); setDeleting(undefined); }}>Rename</Button>
            {deleting?.id === genre.id ? <>
              <Button disabled={writer.pending} onClick={() => void writer.save(
                () => writeCatalog(token, 'delete', `genres/${genre.id}`), 'Genre deleted.', done)} danger>Confirm delete</Button>
              <Button onClick={() => setDeleting(undefined)}>Keep genre</Button>
            </> : <Button disabled={writer.pending} aria-label={`Delete ${genre.name}`} onClick={() => setDeleting(genre)} danger>Delete</Button>}
          </div>
        </li>
      ))}</ul> : <p>No genres found.</p>
    ) : <p role="alert">Genres could not be loaded. <Button onClick={retry}>Try again</Button></p>}
  </>;
}
