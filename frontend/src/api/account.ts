import { bookingApi, validId } from './booking';
import type { PaymentOrder } from './payment';

export type Summary = Pick<PaymentOrder, 'id' | 'status' | 'movieTitle' | 'roomName' | 'showtimeStart' | 'totalAmount'>
  & { seatCount: number };
type Page = { content: Summary[]; totalPages: number };
type Profile = { id: number | bigint; fullName: string; email: string; phoneNumber: string | null; role: string };
const auth = (token: string) => ({ Authorization: `Bearer ${token}` });

export async function readOrders(token: string, page: number, signal: AbortSignal) {
  const { data } = await bookingApi.get<Page>('/booking-orders', {
    headers: auth(token), params: { page, sort: 'createdAt,desc' }, signal,
  });
  return data;
}

export async function readProfile(owner: string, token: string, signal: AbortSignal) {
  const { data } = await bookingApi.get<Profile>('/users/me', { headers: auth(token), signal });
  if (String(data.id) !== owner) throw new Error('Unexpected profile identity.');
  return data;
}

export async function cancelOrder(id: string, token: string) {
  if (!validId(id)) throw new Error('Invalid order ID.');
  await bookingApi.post(`/booking-orders/${id}/cancel`, undefined, { headers: auth(token) });
}
