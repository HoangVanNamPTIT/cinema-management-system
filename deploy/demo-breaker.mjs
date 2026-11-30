import assert from 'node:assert/strict';
import { execFile, spawn } from 'node:child_process';
import { readFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { setTimeout as wait } from 'node:timers/promises';

const script = fileURLToPath(import.meta.url);
const containerId = /^[a-f0-9]{64}$/;

export async function demonstrateBreaker({ compose, metric, health }) {
  const evidence = [];
  const record = row => evidence.push(row);
  const state = async expected => {
    const value = await metric('state', 'state:' + expected);
    if (value === 1) record({ metric: 'state', state: expected.toUpperCase(), value });
    return value === 1;
  };
  const failures = () => metric('calls', 'kind:failed', 'COUNT');
  const successes = () => metric('calls', 'kind:successful', 'COUNT');
  const rejections = () => metric('not.permitted.calls', null, 'COUNT');
  const base = 'http://127.0.0.1:8088/api/v1';
  const config = Object.fromEntries(Array.from(
    (await readFile(new URL('../.tmp/demo/demo.env', import.meta.url), 'utf8'))
      .matchAll(/^([A-Z0-9_]+)='(.*)'\r?$/gm), ([, key, value]) => [key, value],
  ));
  const get = (path, options) => fetch(base + path, { ...options, signal: AbortSignal.timeout(6000) });
  const login = await get('/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email: 'customer-two@cms-demo.example', password: config.DEMO_CUSTOMER_TWO_PASSWORD }),
  });
  assert.equal(login.status, 200, 'Demo customer login failed');
  const headers = { Authorization: 'Bearer ' + (await login.json()).accessToken };
  const movies = await get('/movies?keyword=The%20Lantern%20Road');
  assert.equal(movies.status, 200);
  const movie = (await movies.json()).content.find(item => item.title === 'The Lantern Road');
  assert.ok(movie, 'Seed the demo first');
  const day = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Ho_Chi_Minh', dateStyle: 'short' })
    .format(new Date(Date.now() + 86_400_000));
  const showtimes = await get('/showtimes?movieId=' + movie.id + '&date=' + day);
  assert.equal(showtimes.status, 200);
  const show = (await showtimes.json()).find(item => item.bookingEligible);
  assert.ok(show, 'No bookable demo showtime tomorrow');
  const path = '/showtimes/' + show.id + '/seats';
  async function layout(phase, status) {
    const start = performance.now();
    const response = await get(path, { headers });
    const elapsedMs = Math.round(performance.now() - start);
    const body = await response.json();
    record({ phase, request: 'GET /api/v1' + path, status: response.status, elapsedMs,
      correlation: response.headers.get('x-correlation-id'), code: body.code, seats: body.seats?.length });
    assert.equal(response.status, status, phase);
    if (status === 503) assert.equal(body.code, 'SYS_DEPENDENCY_UNAVAILABLE');
    return elapsedMs;
  }
  const allHealthy = rows => rows.every(row => row.state === 'healthy');
  async function settle(phase) {
    const end = Date.now() + 15_000;
    while (!(await state('half_open'))) {
      assert.ok(Date.now() < end, 'CB01 did not enter HALF_OPEN');
      await wait(250);
    }
    for (let i = 0; i < 3; i++) await layout(phase, 200);
    assert.ok(await state('closed'), 'CB01 did not close after successful probes');
  }
  assert.ok(allHealthy(await health()), 'All seven demo services must be healthy before starting');
  if (!(await state('closed'))) await settle('preflight recovery');
  const initialSuccesses = await successes();
  await layout('baseline', 200);
  assert.ok(await successes() > initialSuccesses, 'CB01 metrics did not observe the successful protected call');

  const target = await compose(['ps', '-q', 'cinema-service']);
  const id = target.stdout.trim();
  assert.ok(target.ok && containerId.test(id), 'Cannot identify the demo Cinema container');
  // The detached watchdog survives runner shutdown. The normal path also restores immediately in finally.
  const watchdog = spawn(process.execPath, [script, '--restore-after-lease', id], {
    detached: true, stdio: 'ignore', windowsHide: true,
  });
  await new Promise((resolve, reject) => { watchdog.once('spawn', resolve); watchdog.once('error', reject); });
  watchdog.unref();
  let failure;
  try {
    const paused = await compose(['pause', 'cinema-service'], undefined, 5000);
    assert.ok(paused.ok, 'Could not pause demo Cinema');
    let slowest = 0;
    for (let i = 0; i < 10; i++) {
      slowest = Math.max(slowest, await layout('Cinema paused', 503));
      if (await state('open')) break;
    }
    assert.ok(evidence.some(row => row.state === 'OPEN'), 'CB01 did not open');
    const failedBefore = await failures();
    const rejectedBefore = await rejections();
    const fast = await layout('CB01 fail-fast', 503);
    const rejectedAfter = await rejections();
    const failedAfter = await failures();
    record({ metric: 'not.permitted.calls', before: rejectedBefore, after: rejectedAfter,
      failedBefore, failedAfter, elapsedMs: fast, downstreamFailureMs: slowest });
    assert.ok(rejectedAfter > rejectedBefore && failedAfter === failedBefore,
      'Fail-fast request did not increment only the rejection counter');
  } catch (error) {
    failure = error.message;
  } finally {
    await compose(['unpause', 'cinema-service'], undefined, 5000);
    let rows = await health();
    const deadline = Date.now() + 25_000;
    while (!allHealthy(rows) && Date.now() < deadline) {
      await wait(500);
      rows = await health();
    }
    if (!allHealthy(rows)) {
      await compose(['up', '-d', '--no-build', '--wait', '--wait-timeout', '60', 'cinema-service'], undefined, 70_000);
      rows = await health();
    }
    record({ phase: 'restoration', services: rows });
    if (allHealthy(rows)) watchdog.kill();
    else failure = 'Compose restoration needs attention. Use Restore Compose services.';
  }
  const opened = evidence.some(row => row.state === 'OPEN');
  const restored = evidence.find(row => row.phase === 'restoration');
  if (opened && allHealthy(restored.services)) {
    try {
      await settle('recovery probe');
    } catch (error) {
      failure ??= error.message;
    }
  }
  return { status: failure ? 'FAIL' : 'PASS', evidence, actual: failure ??
    'Live CB01 opened, rejected a call without recording a downstream failure, then closed after three successful probes. All services restored.' };
}

if (process.argv[2] === '--restore-after-lease' && containerId.test(process.argv[3] ?? '')) {
  await wait(30_000);
  execFile('docker', ['unpause', process.argv[3]], { timeout: 5000, windowsHide: true }, () => {});
}
