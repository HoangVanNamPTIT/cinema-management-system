import axios from 'axios';
import { adminHeaders } from './adminCatalog';
import { bookingApi, validId } from './booking';

export type Schedule = { movieId: string; roomId: string; startTime: string; ticketPrice: number };
export type Showtime = Omit<Schedule, 'movieId' | 'roomId'> & {
  id: number | bigint; movieId: number | bigint; roomId: number | bigint;
  movieTitle: string; roomName: string; scheduleVersion: number | bigint; endTime: string;
  status: 'DRAFT' | 'PUBLISHED' | 'CANCELLED';
  coordinationStatus: 'NONE' | 'BOOKING_IN_PROGRESS' | 'UPDATE_IN_PROGRESS' | 'CANCEL_IN_PROGRESS';
};
export type Filters = { movieId?: string; date?: string; status?: string; page: number };
export type Action = 'create' | 'publish' | 'update' | 'cancel';

export async function readShowtimes(token: string, filters: Filters, signal: AbortSignal) {
  return (await bookingApi.get<{ content: Showtime[]; totalPages: number }>('/admin/showtimes', {
    headers: adminHeaders(token), params: filters, signal,
  })).data;
}

export async function mutateShowtime(token: string, action: Action, id?: string, schedule?: Schedule) {
  let data: string | undefined;
  if (schedule) {
    const { movieId, roomId, startTime, ticketPrice } = schedule;
    if (!validId(movieId) || !validId(roomId)) throw new Error('Invalid schedule references.');
    data = `{"movieId":${movieId},"roomId":${roomId},"startTime":${JSON.stringify(startTime)},"ticketPrice":${ticketPrice}}`;
  }
  const path = '/admin/showtimes' + (id ? '/' + id : '')
    + (action === 'publish' || action === 'cancel' ? '/' + action : '');
  const response = await bookingApi.request({
    method: action === 'update' ? 'put' : 'post', url: path, data,
    headers: { ...adminHeaders(token), ...(data ? { 'Content-Type': 'application/json' } : {}) },
  });
  if (response.status === 202 && (action === 'update' || action === 'cancel')
      && response.data?.operationStatus === 'PROCESSING' && typeof response.data?.operationId === 'string'
      && String(response.data?.showtimeId) === id) return 'pending';
  if (response.status === (action === 'create' ? 201 : 200)
      && validId(String(response.data?.id)) && (!id || String(response.data.id) === id)
      && response.data.coordinationStatus === 'NONE'
      && (action === 'cancel' ? response.data.status === 'CANCELLED'
        : action === 'publish' ? response.data.status === 'PUBLISHED' : true)) return 'complete';
  throw new Error('Unverifiable showtime response.');
}

export function showtimeFailure(error: unknown) {
  const response = axios.isAxiosError(error) ? error.response : undefined;
  const code = response?.data?.code;
  if (!response || response.data?.status !== response.status || response.status >= 500 || typeof code !== 'string') return null;
  const messages: Record<string, string> = {
    CS_SHOWTIME_SCHEDULE_CONFLICT: 'This schedule overlaps another showtime in the same room.',
    CS_SHOWTIME_HAS_BOOKING_HISTORY: 'Booking history prevents updating this showtime.',
    CS_SHOWTIME_ALREADY_STARTED: 'This showtime has already started.',
    CS_SHOWTIME_INVALID_STATE: 'This action is unavailable for the current showtime status.',
    CS_COORDINATION_GUARD_BUSY: 'Another operation is in progress. Refresh the schedule.',
    CS_SHOWTIME_INVALID_MOVIE_REFERENCE: 'Select an available movie.',
    CS_SHOWTIME_INVALID_ROOM_REFERENCE: 'Select an available room.',
    CS_SHOWTIME_BEFORE_RELEASE_DATE: 'The showtime is before the movie release date.',
    CS_SHOWTIME_START_TIME_INVALID: 'Enter a valid future start time.',
    CS_SHOWTIME_MOVIE_HIDDEN: 'This movie is hidden.',
    SYS_VALIDATION_FAILED: 'Check the schedule fields.',
    SYS_INVALID_REQUEST: 'The request was rejected.',
    SYS_OPERATION_ABORTED: 'The operation was aborted.',
    SYS_ACCESS_DENIED: 'This action is unavailable for this account or environment.',
    SYS_AUTHENTICATION_REQUIRED: 'Sign in before making changes.',
    SYS_TOKEN_EXPIRED: 'Your session expired. Sign in again.',
    CS_SHOWTIME_NOT_FOUND: 'Showtime not found.',
  };
  return Object.hasOwn(messages, code) ? messages[code] : null;
}
