import axios from 'axios';
import { bookingApi, validId } from './booking';
import type { MovieDetail } from './catalog';

export type Genre = { id: number | bigint; name: string };
export type AdminMovie = MovieDetail & { isVisible: boolean };
export type RoomShape = { name: string; rowCount: number; columnCount: number };
export type Room = RoomShape & { id: number | bigint; totalSeats: number };
export type Layout = {
  columnCount: number;
  seats: { id: number | bigint; rowNumber: number; columnNumber: number; seatCode: string }[];
};
export type MovieInput = {
  title: string; description: string | null; durationMinutes: number; releaseDate: string; posterUrl: string | null;
};

export const adminHeaders = (token: string) => ({ Authorization: `Bearer ${token}` });

export async function readAdmin<T>(path: string, token: string, signal: AbortSignal, params?: object) {
  return (await bookingApi.get<T>('/admin/' + path, { headers: adminHeaders(token), params, signal })).data;
}

export const readAdminMovies = (token: string, keyword: string, page: number, signal: AbortSignal) =>
  readAdmin<{ content: AdminMovie[]; totalPages: number }>('movies', token, signal, { keyword, page });
export const readAdminMovie = (token: string, id: string, signal: AbortSignal) =>
  readAdmin<AdminMovie>(`movies/${id}`, token, signal);
export const readGenres = (token: string, signal: AbortSignal) => readAdmin<Genre[]>('genres', token, signal);
export const readRooms = (token: string, signal: AbortSignal) => readAdmin<Room[]>('rooms', token, signal);
export const readRoomLayout = (token: string, id: string, signal: AbortSignal) =>
  readAdmin<Layout>(`rooms/${id}/seats`, token, signal);

export async function writeCatalog(token: string, method: 'post' | 'put' | 'delete', path: string, data?: unknown) {
  await bookingApi.request({
    method, url: '/admin/' + path, data,
    headers: { ...adminHeaders(token), ...(typeof data === 'string' ? { 'Content-Type': 'application/json' } : {}) },
  });
}

export function movieBody(input: MovieInput, genreIds: string[]) {
  if (!genreIds.length || !genreIds.every(validId) || new Set(genreIds).size !== genreIds.length) {
    throw new Error('Choose at least one genre.');
  }
  return `${JSON.stringify(input).slice(0, -1)},"genreIds":[${genreIds.join(',')}]}`;
}

const messages: Record<string, string> = {
  SYS_VALIDATION_FAILED: 'Check the submitted fields.',
  CS_INVALID_GENRE_REFERENCE: 'A selected genre is no longer available.',
  CS_GENRE_NAME_ALREADY_EXISTS: 'That genre name is already in use.',
  CS_GENRE_IN_USE: 'This genre is assigned to a movie and cannot be deleted.',
  CS_ROOM_NAME_ALREADY_EXISTS: 'That room name is already in use.',
  CS_ROOM_LAYOUT_CHANGE_BLOCKED: 'The room layout changed. Refresh the room list before renaming.',
  CS_MOVIE_DURATION_CHANGE_BLOCKED: 'An unfinished showtime prevents changing the duration.',
  CS_MOVIE_RELEASE_DATE_CONFLICT: 'The release date conflicts with an existing showtime.',
  CS_MOVIE_HAS_FUTURE_SHOWTIMES: 'A future showtime prevents hiding this movie.',
};

export function catalogProblem(error: unknown) {
  const response = axios.isAxiosError(error) ? error.response : undefined;
  const code = response?.data?.code;
  if (typeof code === 'string' && Object.hasOwn(messages, code)) return messages[code];
  return 'The change could not be confirmed. Refresh before trying again.';
}
