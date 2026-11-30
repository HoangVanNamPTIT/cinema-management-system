import { useCallback } from 'react';
import { Link, useParams, useSearchParams } from 'react-router';
import { getMovie, getShowtimes, isNotFound } from '../api/catalog';
import { classificationName, Poster } from './CatalogPage';
import { useCatalogQuery } from './useCatalogQuery';
import styles from './catalog.module.css';

const timeZone = 'Asia/Ho_Chi_Minh';
const dayFormat = new Intl.DateTimeFormat('sv-SE', { timeZone, dateStyle: 'short' });
const clock = new Intl.DateTimeFormat('en-GB', { timeZone, hour: '2-digit', minute: '2-digit' });
const price = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });

export function MoviePage() {
  const { movieId = '' } = useParams();
  if (!/^[1-9]\d{0,18}$/.test(movieId) || BigInt(movieId) > 9_223_372_036_854_775_807n) return <MissingMovie />;
  return <MovieDetails movieId={movieId} />;
}

function MissingMovie() {
  return <section className={styles.catalog}><h1>Movie not found</h1><Link to="/movies">Browse movies</Link></section>;
}

function MovieDetails({ movieId }: { movieId: string }) {
  const load = useCallback((signal: AbortSignal) => getMovie(movieId, signal), [movieId]);
  const { result, retry } = useCatalogQuery(load);

  if (!result) return <p role="status" className={styles.catalog}>Loading movie…</p>;
  if (!result.value) return isNotFound(result.error) ? <MissingMovie /> : (
    <p role="alert" className={styles.catalog}>Movie could not be loaded. <button onClick={retry}>Try again</button></p>
  );
  const movie = result.value;
  return (
    <section className={styles.catalog}>
      <Link to="/movies">Browse movies</Link>
      <div className={styles.detail}>
        <Poster movie={movie} />
        <div>
          {movie.classification && <span className={styles.status}>{classificationName[movie.classification]}</span>}
          <h1>{movie.title}</h1>
          <p>{movie.genres.map(genre => genre.name).join(', ')} · {movie.durationMinutes} min</p>
          <p>Release date <time dateTime={movie.releaseDate}>{movie.releaseDate}</time></p>
          {movie.description && <p className={styles.description}>{movie.description}</p>}
        </div>
      </div>
      <Showtimes movieId={movieId} />
    </section>
  );
}

function Showtimes({ movieId }: { movieId: string }) {
  const [params, setParams] = useSearchParams();
  const rawDate = params.get('date') ?? '';
  const parsedDate = new Date(rawDate);
  const date = /^\d{4}-\d{2}-\d{2}$/.test(rawDate) && Number.isFinite(parsedDate.valueOf())
    && parsedDate.toISOString().slice(0, 10) === rawDate ? rawDate : dayFormat.format(new Date());
  const load = useCallback((signal: AbortSignal) => getShowtimes(movieId, date, signal), [movieId, date]);
  const { result, retry } = useCatalogQuery(load);

  return (
    <section className={styles.showtimes} aria-labelledby="showtime-title">
      <h2 id="showtime-title">Showtimes</h2>
      <label>Screening date <input type="date" value={date} onChange={event => {
        if (event.currentTarget.value) setParams({ date: event.currentTarget.value });
      }} /></label>
      <p>Vietnam time</p>
      {!result ? <p role="status">Loading showtimes…</p>
        : result.value ? result.value.length === 0 ? <p role="status">No showtimes for this date.</p>
          : <ul className={styles.shows}>
            {result.value.map(show => (
              <li key={String(show.id)}>
                <strong><time dateTime={show.startTime}>{clock.format(new Date(show.startTime))}</time>
                  {' – '}<time dateTime={show.endTime}>{clock.format(new Date(show.endTime))}</time></strong>
                <span>{show.roomName}</span>
                <span>{price.format(show.ticketPrice)}</span>
                {show.bookingEligible ? <Link to={`/showtimes/${show.id}/seats`}>Choose seats</Link>
                  : <span>Booking closed</span>}
              </li>
            ))}
          </ul>
          : <p role="alert">Showtimes could not be loaded. <button onClick={retry}>Try again</button></p>}
    </section>
  );
}
