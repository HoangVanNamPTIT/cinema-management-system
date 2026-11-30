import axios from 'axios';
import { parseApiJson } from './json.ts';

export type Seat = {
  id: number | bigint;
  seatCode: string;
  rowNumber: number;
  columnNumber: number;
  status: 'AVAILABLE' | 'HELD' | 'BOOKED';
};
export type Layout = {
  showtimeId: number | bigint;
  scheduleVersion: number | bigint;
  columnCount: number;
  bookingEligible: boolean;
  ticketPrice: number;
  seats: Seat[];
};
export type Order = {
  id: number | bigint;
  showtimeId: number | bigint;
  status: 'PENDING_PAYMENT' | 'CONFIRMED' | 'CANCELLED' | 'EXPIRED';
  movieTitle: string;
  roomName: string;
  totalAmount: number;
  expiresAt: string;
  seats: { showtimeSeatId: number | bigint; seatCode: string }[];
};
export type Request = { key: string; showtimeId: string; seats: string[] };
export type BookingResult = { kind: 'order'; order: Order } | { kind: 'processing' | 'unknown' | 'rejected'; message: string };

export const bookingApi = axios.create({
  baseURL: '/api/v1',
  allowAbsoluteUrls: false,
  timeout: 10_000,
  transformResponse: [(body: string) => body ? parseApiJson(body) : undefined],
});

export function validId(id: string) {
  return /^[1-9]\d{0,18}$/.test(id) && BigInt(id) <= 9_223_372_036_854_775_807n;
}

export function bookingBody(showtimeId: string, seats: string[]) {
  if (!validId(showtimeId) || seats.length < 1 || seats.length > 6
      || !seats.every(validId) || new Set(seats).size !== seats.length) {
    throw new Error('Invalid booking context.');
  }
  return `{"showtimeId":${showtimeId},"seatIds":[${seats.join(',')}]}`;
}

export async function getLayout(id: string, token: string, signal: AbortSignal) {
  const { data } = await bookingApi.get<Layout>(`/showtimes/${id}/seats`, {
    headers: { Authorization: `Bearer ${token}` },
    signal,
  });
  if (String(data.showtimeId) !== id) throw new Error('Unexpected showtime inventory.');
  return data;
}

export async function submitBooking(request: Request, token: string, replay: boolean): Promise<BookingResult> {
  const unknown: BookingResult = { kind: 'unknown', message: 'The booking outcome is unknown. Check this request again before making another booking.' };
  try {
    const { data, status } = await bookingApi.post<Order & { operationId?: string; operationStatus?: string }>(
      '/booking-orders', bookingBody(request.showtimeId, request.seats), {
        headers: { Authorization: `Bearer ${token}`, 'Idempotency-Key': request.key, 'Content-Type': 'application/json' },
      });
    if (status === 202 && data.operationId === request.key && data.operationStatus === 'PROCESSING') {
      return { kind: 'processing', message: 'Your booking is processing. Check this request again for its result.' };
    }
    if ((status === 200 || status === 201) && String(data.showtimeId) === request.showtimeId && validId(String(data.id))
        && ['PENDING_PAYMENT', 'CONFIRMED', 'CANCELLED', 'EXPIRED'].includes(data.status)
        && Number.isSafeInteger(data.totalAmount) && data.totalAmount > 0 && Array.isArray(data.seats)
        && data.seats.length === request.seats.length
        && request.seats.every(id => data.seats.some(seat => String(seat.showtimeSeatId) === id))
        && Number.isFinite(Date.parse(data.expiresAt))) {
      return { kind: 'order', order: data };
    }
  } catch (error) {
    if (!axios.isAxiosError(error)) return unknown;
    const status = error.response?.status;
    const code = error.response?.data?.code;
    if (error.response?.data?.status !== status) return unknown;
    if (status === 409 && code === 'BK_SEAT_UNAVAILABLE') {
      return { kind: 'rejected', message: 'A selected seat is no longer available. Review the refreshed seats.' };
    }
    if ((status === 409 && (code === 'BK_SHOWTIME_NOT_ELIGIBLE' || code === 'SYS_OPERATION_ABORTED'))
        || (status === 422 && code === 'BK_SEAT_NOT_IN_SHOWTIME')) {
      return { kind: 'rejected', message: 'This booking could not be completed. Review the refreshed availability.' };
    }
    if (!replay && status === 409 && ['BK_INVENTORY_VERSION_MISMATCH', 'CS_COORDINATION_GUARD_BUSY',
      'CS_SCHEDULE_VERSION_MISMATCH'].includes(code)) {
      return { kind: 'rejected', message: 'Availability changed. Review the refreshed seats before trying again.' };
    }
    if (status === 401) {
      return { kind: 'unknown', message: 'Sign in again before checking this booking request.' };
    }
  }
  return unknown;
}
