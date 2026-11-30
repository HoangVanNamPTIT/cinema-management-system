import axios from 'axios';
import { parseApiJson } from './json';

type ApiId = number | bigint;
export type Classification = 'NOW_SHOWING' | 'COMING_SOON';
export type Movie = {
  id: ApiId;
  title: string;
  durationMinutes: number;
  releaseDate: string;
  posterUrl: string | null;
  genres: { id: ApiId; name: string }[];
  classification: Classification | null;
};
export type MovieDetail = Movie & { description: string | null };
type MoviePage = {
  content: Movie[];
  page: number;
  totalPages: number;
};
export type Showtime = {
  id: ApiId;
  roomName: string;
  startTime: string;
  endTime: string;
  ticketPrice: number;
  bookingEligible: boolean;
};

const api = axios.create({
  baseURL: '/api/v1',
  allowAbsoluteUrls: false,
  timeout: 10_000,
  transformResponse: [(body: string) => body ? parseApiJson(body) : undefined],
});

export async function getMovies(keyword: string, classification: Classification | '', page: number, signal: AbortSignal) {
  const { data } = await api.get<MoviePage>('/movies', {
    params: { keyword: keyword || undefined, classification: classification || undefined, page },
    signal,
  });
  return data;
}

export async function getMovie(id: string, signal: AbortSignal) {
  const { data } = await api.get<MovieDetail>(`/movies/${encodeURIComponent(id)}`, { signal });
  return data;
}

export async function getShowtimes(movieId: string, date: string, signal: AbortSignal) {
  const { data } = await api.get<Showtime[]>('/showtimes', { params: { movieId, date }, signal });
  return data;
}

export function isNotFound(error: unknown) {
  return axios.isAxiosError(error) && error.response?.status === 404;
}
