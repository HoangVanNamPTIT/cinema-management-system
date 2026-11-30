import { ActionLink } from '../ActionLink';
import { Button } from 'antd';
import { useCallback } from 'react';
import type { FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router';
import { getMovies } from '../api/catalog';
import type { Classification, Movie } from '../api/catalog';
import { useCatalogQuery } from './useCatalogQuery';
import styles from './catalog.module.css';

export const classificationName = { NOW_SHOWING: 'Now showing', COMING_SOON: 'Coming soon' };

export function Poster({ movie }: { movie: Movie }) {
  return (
    <div className={styles.poster}>
      {movie.posterUrl && <img src={movie.posterUrl} alt="" loading="lazy" referrerPolicy="no-referrer"
        onError={event => { event.currentTarget.hidden = true; }} />}
    </div>
  );
}

export function CatalogPage() {
  const [search, setSearch] = useSearchParams();
  const keyword = Array.from(search.get('keyword')?.trim() ?? '').slice(0, 100).join('');
  const filter = search.get('classification');
  const classification: Classification | '' = filter === 'NOW_SHOWING' || filter === 'COMING_SOON' ? filter : '';
  const rawPage = Number(search.get('page') ?? '0');
  const page = Number.isInteger(rawPage) && rawPage >= 0 && rawPage <= 2_147_483_647 ? rawPage : 0;
  const load = useCallback((signal: AbortSignal) => getMovies(keyword, classification, page, signal),
    [keyword, classification, page]);
  const { result, retry } = useCatalogQuery(load);

  function query(nextKeyword: string, nextClassification: string, nextPage: number) {
    const params = new URLSearchParams();
    if (nextKeyword) params.set('keyword', nextKeyword);
    if (nextClassification) params.set('classification', nextClassification);
    if (nextPage) params.set('page', String(nextPage));
    return params;
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const field = event.currentTarget.elements.namedItem('keyword') as HTMLInputElement;
    const value = field.value.trim();
    field.setCustomValidity(Array.from(value).length > 100 ? 'Enter at most 100 characters.' : '');
    if (field.reportValidity()) setSearch(query(value, classification, 0));
  }

  const featured = !keyword && !classification && page === 0
    ? result?.value?.content.find(movie => movie.classification === 'NOW_SHOWING' && movie.posterUrl) : undefined;
  return (
    <section className={styles.catalog} aria-labelledby="catalog-title">
      {featured && <div className={styles.hero}>
        <Poster movie={featured} />
        <div>
          <span className={styles.status}>Now showing</span>
          <h2>{featured.title}</h2>
          <p>{featured.genres.map(genre => genre.name).join(', ')} · {featured.durationMinutes} min</p>
          <ActionLink primary to={`/movies/${featured.id}`}>Find showtimes</ActionLink>
        </div>
      </div>}
      <h1 id="catalog-title">Movies</h1>
      <form className={styles.search} role="search" onSubmit={submit} key={keyword}>
        <label className={styles.searchLabel}>Movie title
          <input type="search" name="keyword" defaultValue={keyword} placeholder="Search by title"
            onInput={event => event.currentTarget.setCustomValidity('')} />
        </label>
        <Button type="primary" htmlType="submit">Search</Button>
      </form>
      <nav className={styles.filters} aria-label="Movie classification">
        {(['', 'NOW_SHOWING', 'COMING_SOON'] as const).map(value => (
          <Link key={value} aria-current={classification === value ? 'true' : undefined}
            to={{ search: query(keyword, value, 0).toString() }}>
            {value ? classificationName[value] : 'All movies'}
          </Link>
        ))}
      </nav>
      {!result ? <p role="status">Loading movies…</p>
        : result.value ? <>
          {result.value.content.length === 0 ? <p role="status">No movies found.</p>
            : <ul className={styles.grid}>
              {result.value.content.map(movie => (
                <li key={String(movie.id)}>
                  <Link className={styles.movie} to={`/movies/${movie.id}`}>
                    <Poster movie={movie} />
                    <div className={styles.movieText}>
                      {movie.classification && <span className={styles.status}>{classificationName[movie.classification]}</span>}
                      <h2>{movie.title}</h2>
                      <p>{movie.genres.map(genre => genre.name).join(', ')} · {movie.durationMinutes} min</p>
                    </div>
                  </Link>
                </li>
              ))}
            </ul>}
          {(page > 0 || result.value.totalPages > 1) && (
            <nav className={styles.pagination} aria-label="Movie pages">
              {page > 0 && <Link to={{ search: query(keyword, classification, page - 1).toString() }}>Previous</Link>}
              <span>Page {page + 1}</span>
              {page + 1 < result.value.totalPages && (
                <Link to={{ search: query(keyword, classification, page + 1).toString() }}>Next</Link>
              )}
            </nav>
          )}
        </> : <p role="alert">Movies could not be loaded. <Button onClick={retry}>Try again</Button></p>}
    </section>
  );
}
