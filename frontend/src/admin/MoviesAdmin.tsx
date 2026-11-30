import { ActionLink } from '../ActionLink';
import { Button } from 'antd';
import { useCallback, useState } from 'react';
import { Link, useParams } from 'react-router';
import { validId } from '../api/booking';
import { movieBody, readAdminMovie, readAdminMovies, readGenres, writeCatalog } from '../api/adminCatalog';
import type { AdminMovie, Genre } from '../api/adminCatalog';
import { useCatalogQuery } from '../catalog/useCatalogQuery';
import { CatalogFeedback, useAdminToken, useCatalogWrite } from './catalogControls';
import styles from './admin.module.css';

export function MoviesAdmin() {
  const token = useAdminToken();
  const [search, setSearch] = useState({ keyword: '', page: 0 });
  const load = useCallback((signal: AbortSignal) => readAdminMovies(token, search.keyword, search.page, signal), [token, search]);
  const { result, retry } = useCatalogQuery(load);
  return <>
    <h1>Movies</h1>
    <p><ActionLink primary to="new">Add movie</ActionLink></p>
    <form className={styles.actions} onSubmit={event => {
      event.preventDefault();
      const field = event.currentTarget.elements.namedItem('keyword') as HTMLInputElement;
      const keyword = field.value.trim();
      field.setCustomValidity([...keyword].length > 100 ? 'Enter at most 100 characters.' : '');
      if (field.reportValidity()) setSearch({ keyword, page: 0 });
    }}>
      <label>Movie title <input name="keyword" type="search" onInput={event => event.currentTarget.setCustomValidity('')} /></label>
      <Button type="primary" htmlType="submit">Search</Button>
    </form>
    {!result ? <p role="status">Loading movies…</p> : result.value ? <>
      {result.value.content.length ? <ul className={styles.records}>{result.value.content.map(movie => (
        <li key={String(movie.id)}><Link to={String(movie.id)}>{movie.title}</Link>
          <span>{movie.isVisible ? 'Visible' : 'Hidden'} · {movie.durationMinutes} min</span></li>
      ))}</ul> : <p>No movies found.</p>}
      {(search.page > 0 || search.page + 1 < result.value.totalPages) && <nav className={styles.actions} aria-label="Movie pages">
        <Button disabled={!search.page} onClick={() => setSearch({ ...search, page: search.page - 1 })}>Previous</Button>
        <span>Page {search.page + 1}</span>
        <Button disabled={search.page + 1 >= result.value.totalPages} onClick={() => setSearch({ ...search, page: search.page + 1 })}>Next</Button>
      </nav>}
    </> : <p role="alert">Movies could not be loaded. <Button onClick={retry}>Try again</Button></p>}
  </>;
}

export function MovieAdminEditor() {
  const { movieId } = useParams();
  if (movieId && !validId(movieId)) return <><h1>Movie not found</h1><Link to="/admin/movies">Movies</Link></>;
  return <LoadEditor key={movieId ?? 'new'} id={movieId} />;
}

function LoadEditor({ id }: { id?: string }) {
  const token = useAdminToken();
  const load = useCallback(async (signal: AbortSignal) => {
    const [genres, movie] = await Promise.all([readGenres(token, signal), id ? readAdminMovie(token, id, signal) : undefined]);
    return { genres, movie };
  }, [token, id]);
  const { result, retry } = useCatalogQuery(load);
  return <>
    <p><Link to="/admin/movies">Movies</Link></p>
    <h1>{id ? 'Edit movie' : 'Add movie'}</h1>
    {!result ? <p role="status">Loading movie form…</p> : result.value
      ? <MovieForm {...result.value} token={token} /> : <p role="alert">The movie form could not be loaded. <Button onClick={retry}>Try again</Button></p>}
  </>;
}

function MovieForm({ movie, genres, token }: { movie?: AdminMovie; genres: Genre[]; token: string }) {
  const [visible, setVisible] = useState(movie?.isVisible);
  const [saved, setSaved] = useState(false);
  const [confirming, confirm] = useState(false);
  const writer = useCatalogWrite();
  return <>
    <CatalogFeedback {...writer} />
    {!genres.length && <p><ActionLink to="/admin/genres">Add a genre</ActionLink> before creating a movie.</p>}
    {movie && <p>{visible ? 'Visible' : 'Hidden'}</p>}
    {!saved && <form className={styles.form} onSubmit={event => {
      event.preventDefault();
      const data = new FormData(event.currentTarget);
      const genres = data.getAll('genre').map(String);
      const title = String(data.get('title')).trim();
      const field = event.currentTarget.elements.namedItem('title') as HTMLInputElement;
      field.setCustomValidity(!title || [...title].length > 255 ? 'Enter a title of 1 to 255 characters.'
        : !genres.length ? 'Choose at least one genre.' : '');
      if (!field.reportValidity()) return;
      const input = movieBody({
        title, description: String(data.get('description')) || null,
        durationMinutes: Number(data.get('duration')), releaseDate: String(data.get('release')),
        posterUrl: String(data.get('poster')).trim() || null,
      }, genres);
      void writer.save(() => writeCatalog(token, movie ? 'put' : 'post', movie ? `movies/${movie.id}` : 'movies', input),
        movie ? 'Movie saved.' : 'Movie created.', () => { if (!movie) setSaved(true); });
    }}>
      <fieldset disabled={writer.pending} onInput={event => {
        const title = (event.currentTarget.form?.elements.namedItem('title')) as HTMLInputElement;
        title.setCustomValidity('');
      }}>
        <label>Title <input name="title" defaultValue={movie?.title} required /></label>
        <label>Description <textarea name="description" defaultValue={movie?.description ?? ''} /></label>
        <label>Duration (minutes) <input name="duration" type="number" min="1" max="600" required defaultValue={movie?.durationMinutes} /></label>
        <label>Release date <input name="release" type="date" required defaultValue={movie?.releaseDate} /></label>
        <label>Poster URL <input name="poster" maxLength={1024} defaultValue={movie?.posterUrl ?? ''} /></label>
        <fieldset><legend>Genres</legend>
          {genres.map(genre => <label key={String(genre.id)}><input name="genre" type="checkbox" value={String(genre.id)}
            defaultChecked={movie?.genres.some(item => item.id === genre.id)} /> {genre.name}</label>)}
        </fieldset>
        <Button disabled={!genres.length} type="primary" htmlType="submit">{movie ? 'Save movie' : 'Create movie'}</Button>
      </fieldset>
    </form>}
    {movie && visible && (confirming ? <p className={styles.actions}>
      <Button disabled={writer.pending} onClick={() => void writer.save(
        () => writeCatalog(token, 'post', `movies/${movie.id}/hide`), 'Movie hidden.', () => { setVisible(false); confirm(false); })} danger>Confirm hide</Button>
      <Button onClick={() => confirm(false)}>Keep visible</Button>
    </p> : <p><Button disabled={writer.pending} onClick={() => confirm(true)} danger>Hide movie</Button></p>)}
  </>;
}
