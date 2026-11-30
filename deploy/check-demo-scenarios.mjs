import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { setTimeout as wait } from 'node:timers/promises';

const config = Object.fromEntries(Array.from(
  (await readFile(process.env.CMS_DEMO_ENV ?? '.tmp/demo/demo.env', 'utf8'))
    .matchAll(/^([A-Z0-9_]+)='(.*)'\r?$/gm),
  ([, key, value]) => [key, value],
));
const base = 'http://127.0.0.1:8088/api/v1';
async function request(path, { token, body, key, method = body ? 'POST' : 'GET' } = {}) {
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body) headers['Content-Type'] = 'application/json';
  if (key) headers['Idempotency-Key'] = key;
  const response = await fetch(base + path, {
    method, headers, body: body ? JSON.stringify(body) : undefined, signal: AbortSignal.timeout(15_000),
  });
  const text = await response.text();
  const data = text ? JSON.parse(text) : {};
  const correlation = response.headers.get('x-correlation-id');
  if (path !== '/auth/login') {
    const evidence = { request: method + ' ' + path, status: response.status, correlation };
    if (data.code) evidence.code = data.code;
    if (data.id != null) evidence.id = data.id;
    if (data.status != null) evidence.state = data.status;
    if (Array.isArray(data.seats)) evidence.seats = data.seats.length;
    if (Array.isArray(data.content)) evidence.records = data.content.length;
    if (Array.isArray(data)) evidence.records = data.length;
    console.log('EVIDENCE ' + JSON.stringify(evidence));
  }
  return { status: response.status, data, correlation };
}
function expect(result, status) {
  assert.equal(result.status, status, `${result.data.code ?? 'Unexpected response'} (${result.correlation})`);
  return result.data;
}
async function login(email, password) {
  return expect(await request('/auth/login', { body: { email, password } }), 200).accessToken;
}
const dayFormat = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Ho_Chi_Minh', dateStyle: 'short' });
const date = delta => dayFormat.format(new Date(Date.now() + delta * 86_400_000));
const catalog = expect(await request('/movies?keyword=The%20Lantern%20Road'), 200).content;
const movie = catalog.find(item => item.title === 'The Lantern Road');
assert.ok(movie, 'Run the demo seed first');
const scenario = process.argv[2];
assert.ok(['concurrency', 'idempotency', 'cancellation', 'inventory'].includes(scenario), 'Use concurrency, idempotency, cancellation or inventory');
const customer = await login('customer-two@cms-demo.example', config.DEMO_CUSTOMER_TWO_PASSWORD);
const admin = scenario === 'cancellation'
  ? await login(config.CMS_USER_ADMIN_EMAIL, config.CMS_USER_ADMIN_PASSWORD) : undefined;
let screening;
let cleanupScreening;
if (scenario === 'cancellation') {
  const rooms = expect(await request('/admin/rooms', { token: admin }), 200);
  const room = rooms.find(item => item.name === 'Demo Aurora');
  assert.ok(room);
  // The seed owns days 0?6 and never schedules screenings at 06:00.
  const startTime = new Date(`${date(1)}T06:00:00+07:00`).toISOString();
  screening = expect(await request('/admin/showtimes', {
    token: admin, body: { movieId: movie.id, roomId: room.id, startTime, ticketPrice: 95000 },
  }), 201);
  cleanupScreening = async () => {
    const path = `/admin/showtimes/${screening.id}/cancel`;
    const result = await request(path, { token: admin, method: 'POST' });
    assert.ok([200, 202].includes(result.status), `${result.status} ${result.data.code}`);
    for (let attempt = 0; attempt < 30; attempt++) {
      const list = expect(await request(`/admin/showtimes?roomId=${room.id}&date=${date(1)}`, { token: admin }), 200);
      if (list.content.some(item => item.id === screening.id && item.status === 'CANCELLED')) return;
      await wait(500);
    }
    throw new Error(`Cancellation did not settle for screening ${screening.id}`);
  };
} else {
  screening = expect(await request(`/showtimes?movieId=${movie.id}&date=${date(1)}`), 200)
    .find(item => item.bookingEligible);
  assert.ok(screening, 'No bookable screening tomorrow');
}
const orders = [];
try {
  if (scenario === 'cancellation') {
    expect(await request(`/admin/showtimes/${screening.id}/publish`, { token: admin, method: 'POST' }), 200);
  }
  const layout = expect(await request(`/showtimes/${screening.id}/seats`, { token: customer }), 200);
  assert.ok(layout.bookingEligible);
  const seat = layout.seats.find(item => item.status === 'AVAILABLE');
  assert.ok(seat);
  if (scenario === 'inventory') {
    console.log(`PASS inventory screening ${screening.id}, ${layout.seats.length} seats, correlation routing available`);
  } else {
    const body = { showtimeId: screening.id, seatIds: [seat.id] };
    const first = { token: customer, body, key: crypto.randomUUID() };
    if (scenario === 'concurrency') {
      const other = await login('customer-one@cms-demo.example', config.DEMO_CUSTOMER_ONE_PASSWORD);
      const second = { token: other, body, key: crypto.randomUUID() };
      const results = await Promise.all([first, second].map(async entry => {
        const result = await request('/booking-orders', entry);
        if (result.status === 201) orders.push({ id: result.data.id, token: entry.token });
        return { entry, result };
      }));
      const winner = results.find(item => item.result.status === 201);
      const loser = results.find(item => item.result.status === 409);
      assert.ok(winner && loser, JSON.stringify(results.map(({ result }) => [result.status, result.data.code])));
      assert.ok(['BK_SEAT_UNAVAILABLE', 'CS_COORDINATION_GUARD_BUSY'].includes(loser.result.data.code));
      const blocked = await request('/booking-orders', { ...loser.entry, key: crypto.randomUUID() });
      assert.equal(blocked.status, 409);
      assert.equal(blocked.data.code, 'BK_SEAT_UNAVAILABLE');
      const replay = await request('/booking-orders', winner.entry);
      assert.ok([200, 201].includes(replay.status));
      assert.equal(replay.data.id, winner.result.data.id);
      console.log(`PASS one seat winner, loser ${loser.result.data.code}, follow-up BK_SEAT_UNAVAILABLE, same-key order replay; correlations ${winner.result.correlation}, ${loser.result.correlation}, ${replay.correlation}`);
    } else if (scenario === 'idempotency') {
      const order = expect(await request('/booking-orders', first), 201);
      orders.push({ id: order.id, token: customer });
      const replay = expect(await request('/booking-orders', first), 200);
      assert.equal(replay.id, order.id);
      console.log('PASS same key returned original order ' + order.id);
    } else {
      const order = expect(await request('/booking-orders', first), 201);
      orders.push({ id: order.id, token: customer });
      await cleanupScreening();
      cleanupScreening = undefined;
      let cancelled;
      for (let attempt = 0; attempt < 30; attempt++) {
        cancelled = expect(await request(`/booking-orders/${order.id}`, { token: customer }), 200);
        if (cancelled.status === 'CANCELLED') break;
        await wait(500);
      }
      assert.equal(cancelled.status, 'CANCELLED');
      const publicShows = expect(await request(`/showtimes?movieId=${movie.id}&date=${date(1)}`), 200);
      assert.ok(publicShows.every(show => show.id !== screening.id));
      orders.length = 0;
      console.log(`PASS coordinated cancellation, screening ${screening.id} and order ${order.id} cancelled`);
    }
  }
} finally {
  if (cleanupScreening) await cleanupScreening();
  else for (const order of orders) {
    const result = await request(`/booking-orders/${order.id}/cancel`, { token: order.token, method: 'POST' });
    if (![200, 204].includes(result.status)) {
      const detail = expect(await request(`/booking-orders/${order.id}`, { token: order.token }), 200);
      assert.ok(['CANCELLED', 'EXPIRED'].includes(detail.status), `Release order ${order.id}: ${detail.status}`);
    }
  }
}
