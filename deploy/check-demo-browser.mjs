import assert from 'node:assert/strict';
import http from 'node:http';
import { setTimeout as sleep } from 'node:timers/promises';
import { mkdir, writeFile } from 'node:fs/promises';

const gatewayOnly = process.argv.includes('--gateway-only');
const output = process.argv.includes('--recover-payment') ? '.tmp/demo/ref-browser/recovery' : '.tmp/demo/ref-browser';
await mkdir(output, { recursive: true });
const origin = 'http://127.0.0.1:8088';
async function waitFor(fn) {
  for (let i = 0; i < 100; i++) {
    const result = await fn().catch(() => null);
    if (result) return result;
    await sleep(150);
  }
  throw new Error('Smoke readiness or assertion timed out');
}
const target = await waitFor(async () => (await (await fetch('http://127.0.0.1:59230/json/list')).json())
  .find(entry => entry.type === 'page'));
const ws = new WebSocket(target.webSocketDebuggerUrl);
await new Promise((resolve, reject) => {
  ws.addEventListener('open', resolve, { once: true });
  ws.addEventListener('error', reject, { once: true });
});
let seq = 0;
const pending = new Map();
ws.addEventListener('message', ({ data }) => {
  const msg = JSON.parse(data);
  const call = pending.get(msg.id);
  if (!call) return;
  pending.delete(msg.id);
  if (msg.error) call.reject(new Error(msg.error.message));
  else call.resolve(msg.result);
});
function send(method, params = {}) {
  const id = ++seq;
  const result = new Promise((resolve, reject) => pending.set(id, { resolve, reject }));
  ws.send(JSON.stringify({ id, method, params }));
  return result;
}
async function evalValue(expression) {
  const response = await send('Runtime.evaluate', { expression, returnByValue: true });
  if (response.exceptionDetails) throw new Error('Browser operation failed');
  return response.result.value;
}
async function page(path, heading) {
  await waitFor(() => evalValue(`location.pathname === ${JSON.stringify(path)}
      && document.querySelector('h1')?.textContent === ${JSON.stringify(heading)}`));
}
function navigate(path) {
  return send('Page.navigate', { url: origin + path });
}
async function submit(values) {
  await evalValue(`(() => {
    for (const [id, value] of Object.entries(${JSON.stringify(values)})) {
      const field = document.getElementById(id);
      Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(field, value);
      field.dispatchEvent(new Event('input', { bubbles: true }));
    }
    document.querySelector('button[type=submit]').click();
  })()`);
}

const visible = text => waitFor(() => evalValue(`document.body.innerText.includes(${JSON.stringify(text)})`));
const click = text => evalValue(`Array.from(document.querySelectorAll('a,button')).find(item => item.textContent.trim() === ${JSON.stringify(text)}).click()`);
async function capture(name) {
  const { data } = await send('Page.captureScreenshot', { format: 'png' });
  await writeFile(`${output}/${name}.png`, Buffer.from(data, 'base64'));
}
const api = origin + '/api/v1';
const json = { 'Content-Type': 'application/json' };

async function checkProblem(path, status, code, request) {
  const response = await fetch(origin + path, request);
  assert.equal(response.status, status, path);
  assert.match(response.headers.get('content-type'), /^application\/problem\+json/);
  const problem = await response.json();
  assert.equal(problem.status, status);
  assert.equal(problem.code, code);
  assert.equal(response.headers.get('x-correlation-id'), problem.correlationId);
  console.log('EVIDENCE ' + JSON.stringify({ request: (request?.method ?? 'GET') + ' ' + path,
    status: response.status, code: problem.code, correlation: problem.correlationId }));
}

try {
  const catalogue = await fetch(api + '/movies');
  assert.equal(catalogue.status, 200);
  const { content } = await catalogue.json();
  assert.ok(content.length);
  console.log('EVIDENCE ' + JSON.stringify({ request: 'GET /api/v1/movies', status: catalogue.status,
    records: content.length, correlation: catalogue.headers.get('x-correlation-id') }));
  const deep = await fetch(origin + '/admin/showtimes');
  assert.equal(deep.status, 200);
  assert.match(deep.headers.get('content-type'), /^text\/html/);
  const entry = (await deep.text()).match(/src="([^"]+\.js)"/)[1];
  assert.match((await fetch(origin + entry)).headers.get('content-type'), /javascript/);
  assert.equal((await fetch(origin + '/assets/missing.js')).status, 404);
  await checkProblem('/api/v1/users/me', 401, 'SYS_AUTHENTICATION_REQUIRED');
  await checkProblem('/api/v1/movies/123', 404, 'CS_MOVIE_NOT_FOUND');
  await new Promise((resolve, reject) => {
    http.get(origin + '/api/v1/movies/123', res => {
      const names = res.rawHeaders.filter((_, index) => index % 2 === 0).map(name => name.toLowerCase());
      assert.equal(names.filter(name => name === 'x-correlation-id').length, 1);
      res.resume();
      res.on('end', resolve);
    }).on('error', reject);
  });
  for (const path of ['/api', '/api/v1/missing', '/internal/v1/test', '/actuator/health']) {
    const response = await fetch(origin + path);
    assert.ok(response.status >= 400, path);
    assert.doesNotMatch(await response.text(), /<div id="root">/);
  }
  const admin = { email: process.env.CMS_USER_ADMIN_EMAIL, password: process.env.CMS_USER_ADMIN_PASSWORD };
  const login = await fetch(api + '/auth/login', { method: 'POST', headers: json, body: JSON.stringify(admin) });
  assert.equal(login.status, 200);
  const authorization = { ...json, Authorization: 'Bearer ' + (await login.json()).accessToken };
  await checkProblem('/api/v1/admin/showtimes/1', 403, 'SYS_ACCESS_DENIED',
    { method: 'PUT', headers: authorization, body: '{}' });
  if (gatewayOnly) {
    console.log('PASS Gateway routing, ProblemDetail, correlation and UPDATE denial');
  } else {
    const customer = { email: 'customer-one@cms-demo.example', password: process.env.DEMO_CUSTOMER_ONE_PASSWORD };
    await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false });
    await navigate('/movies');
    await page('/movies', 'Movies');
    await visible('The Lantern Road');
    await waitFor(() => evalValue("Array.from(document.images).some(image => image.complete && image.naturalWidth > 0)"));
    await capture('catalog');
    await send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 1, mobile: true });
    assert.equal(await evalValue('document.documentElement.scrollWidth <= innerWidth'), true);
    await capture('catalog-mobile');
    await send('Emulation.setDeviceMetricsOverride', { width: 1440, height: 1000, deviceScaleFactor: 1, mobile: false });
    await click('Find showtimes');
    await visible('Choose seats');
    await capture('showtimes');
    await click('Choose seats');
    await page('/login', 'Sign in');
    await submit(customer);
    await visible('Choose seats');
    await visible('Price per seat');
    const available = 'button[data-status="AVAILABLE"]:not(:disabled)';
    await waitFor(() => evalValue(`Boolean(document.querySelector(${JSON.stringify(available)}))`));
    await evalValue(`document.querySelector(${JSON.stringify(available)}).click()`);
    await waitFor(() => evalValue("Boolean(document.querySelector('button[aria-pressed=true]'))"));
    await capture('seats');
    await click('Book selected seats');
    await visible('Continue to payment');
    await click('Continue to payment');
    await visible('Start payment');
    const paymentPath = await evalValue('location.pathname');
    const apiOrder = paymentPath.match(/^\/orders\/(\d+)\/payment$/)?.[1];
    assert.ok(apiOrder);
    let dropped = false;
    if (process.argv.includes('--recover-payment')) {
      ws.addEventListener('message', ({ data }) => {
        const event = JSON.parse(data);
        if (event.method !== 'Fetch.requestPaused') return;
        const { requestId, responseStatusCode } = event.params;
        if (!dropped && responseStatusCode === 200) {
          dropped = true;
          console.log('EVIDENCE ' + JSON.stringify({ request: 'POST /api/v1/booking-orders/' + apiOrder + '/payments',
            status: responseStatusCode, state: 'RESPONSE_DROPPED_IN_BROWSER' }));
          void send('Fetch.failRequest', { requestId, errorReason: 'ConnectionClosed' });
        } else {
          void send('Fetch.continueResponse', { requestId });
        }
      });
      await send('Fetch.enable', { patterns: [{ urlPattern: '*/api/v1/booking-orders/*/payments', requestStage: 'Response' }] });
    }
    await click('Start payment');
    if (process.argv.includes('--recover-payment')) {
      await waitFor(async () => dropped);
      const action = await waitFor(() => evalValue(`document.body.innerText.includes('Valid ticket') ? 'ticket'
        : Array.from(document.querySelectorAll('button')).some(button => button.textContent === 'Retry same request') && 'replay'`));
      if (action === 'replay') await click('Retry same request');
      await send('Fetch.disable');
    }
    await visible('Valid ticket');
    if (dropped) console.log('EVIDENCE ' + JSON.stringify({ request: 'Browser ticket view', state: 'VALID_TICKET' }));
    if (dropped) console.log('PASS payment recovered after the browser dropped the successful payment response');
    await capture('ticket');
    await click('Orders');
    await page('/orders', 'Your orders');
    await visible('Confirmed');
    await click('Profile');
    await page('/account', 'Your profile');
    await click('Sign out');
    await navigate('/admin');
    await page('/login', 'Sign in');
    await submit(admin);
    await page('/admin', 'Administration');
    await capture('admin');
    for (const [path, label] of [
      ['movies', 'Movies'], ['genres', 'Genres'], ['rooms', 'Rooms'], ['showtimes', 'Showtimes'],
      ['users', 'Users'], ['orders', 'Orders'], ['payments', 'Payments'],
    ]) {
      await evalValue(`document.querySelector('aside a[href="/admin/${path}"]').click()`);
      await page('/admin/' + path, label);
      if (path === 'movies') {
        await visible('The Lantern Road');
        await click('The Lantern Road');
        await visible('Save movie');
        assert.equal(await evalValue("document.querySelector('input[name=title]').value"), 'The Lantern Road');
      }
      if (path === 'showtimes') {
        await waitFor(() => evalValue("Array.from(document.querySelectorAll('button')).some(button => button.textContent === 'Add showtime' && !button.disabled)"));
        await visible('Cancel showtime');
        assert.equal(await evalValue("Array.from(document.querySelectorAll('button')).some(button => button.textContent === 'Edit')"), false);
        await click('Add showtime');
        await visible('New showtime');
      }
      if (['users', 'orders', 'payments'].includes(path)) {
        await waitFor(() => evalValue(`Boolean(document.querySelector('table[aria-label="${label}"] tbody tr'))`));
      }
    }
    await visible('success');
    await capture('admin-payments');
    const result = 'PASS deployed Edge catalog, posters, mobile width, automatic showtime date, sign-in, seat selection, booking, payment, valid ticket, order history, admin navigation and payment records, Gateway checks and demo UPDATE denial';
    await writeFile(`${output}/results.txt`, result + '\n');
    console.log(result);
  }
} catch (error) {
  await capture('failure');
  console.error(await evalValue(`[location.pathname, ...Array.from(document.querySelectorAll('[role=alert], [role=status]'), node => node.textContent)]`));
  throw error;
} finally { ws.close(); }
