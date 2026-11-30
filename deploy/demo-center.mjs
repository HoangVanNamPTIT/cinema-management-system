import { execFile } from 'node:child_process';
import { readFile } from 'node:fs/promises';
import { createServer } from 'node:http';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../', import.meta.url));
const address = '127.0.0.1:8099';
const origin = 'http://' + address;
const composeArgs = ['compose', '--env-file', '.tmp/demo/demo.env', '-p', 'cms-demo'];
const services = ['frontend', 'api-gateway', 'user-service', 'cinema-service', 'booking-service', 'payment-service', 'mysql'];

function run(executable, args, input, timeout = 120_000) {
  return new Promise(resolve => {
    const child = execFile(executable, args, { cwd: root, timeout, windowsHide: true }, (error, stdout) => {
      resolve({ ok: !error, stdout, failure: error?.killed ? 'Command timed out' : 'Command failed' });
    });
    child.stdin?.on('error', () => {});
    child.stdin?.end(input);
  });
}
const compose = (args, input, timeout) => run('docker', [...composeArgs, ...args], input, timeout);
const apiProbe = name => run(process.execPath, ['deploy/check-demo-scenarios.mjs', name]);
const browserProbe = flag => run('powershell.exe', [
  '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', 'deploy/check-demo-browser.ps1', flag,
]);

// Display only the deliberately projected evidence records. Child stderr and raw response bodies stay private.
function observations(stdout) {
  const records = [];
  for (const line of stdout.split(/\r?\n/)) {
    if (!line.startsWith('EVIDENCE ')) continue;
    const row = JSON.parse(line.slice(9));
    records.push(Object.fromEntries(Object.entries(row).filter(([key]) =>
      ['request', 'status', 'code', 'correlation', 'id', 'seats', 'records', 'state'].includes(key))));
  }
  return records;
}
async function health() {
  const result = await compose(['ps', '-a', '--format', 'json'], undefined, 10_000);
  if (!result.ok) return services.map(service => ({ service, state: 'Docker unavailable' }));
  const source = result.stdout.trim();
  const rows = source ? (source.startsWith('[') ? JSON.parse(source) : source.split(/\r?\n/).map(JSON.parse)) : [];
  return services.map(service => {
    const row = rows.find(item => item.Service === service);
    return { service, state: row?.Health || row?.State || 'missing' };
  });
}
const metric = async (name, tag) => {
  const route = '/actuator/metrics/resilience4j.circuitbreaker.' + name + '?tag=name:CB01&tag=' + tag;
  const result = await compose(['exec', '-T', 'booking-service', 'bash', '/app/java-health.sh', route], undefined, 10_000);
  if (!result.ok) throw new Error('Metric unavailable');
  return JSON.parse(result.stdout.slice(result.stdout.indexOf('{'))).measurements[0].value;
};

const scenarios = {
  gateway: ['API Gateway', 'Cinema catalog 200; protected route 401, movie missing 404, UPDATE denied 403', () => browserProbe('-GatewayOnly')],
  isolation: ['Database isolation', 'Four owned schema reads succeed; all twelve foreign reads are denied', async () => {
    const script = await readFile(new URL('check-demo-isolation.sh', import.meta.url), 'utf8');
    const result = await compose(['exec', '-T', 'mysql', 'bash'], script.replaceAll('\r\n', '\n'));
    const rows = result.stdout.split(/\r?\n/).filter(line => /^PASS (user|cinema|booking|payment) runtime /.test(line));
    return { ...result, ok: result.ok && rows.length === 4, evidence: rows };
  }],
  concurrency: ['Concurrent booking', 'Exactly one seat hold, one rejected competitor, then release the pending order', () => apiProbe('concurrency')],
  idempotency: ['Idempotency', 'First request returns 201; same key and payload return 200 and the original order', () => apiProbe('idempotency')],
  payment: ['Payment recovery', 'A successful payment response is dropped in Edge and the browser recovers a valid ticket', () => browserProbe('-RecoverPayment')],
  cancellation: ['Distributed cancellation', 'Cinema marks its fixture cancelled; Booking cancels the pending order; public showtime disappears', () => apiProbe('cancellation')],
  breaker: ['Circuit Breaker', 'Runtime CB01 metrics record CLOSED -> OPEN -> HALF_OPEN -> CLOSED and rejected calls', async () => {
    const state = await metric('state', 'state:closed');
    const before = await metric('calls', 'kind:successful');
    const probe = await apiProbe('inventory');
    const after = await metric('calls', 'kind:successful');
    return {
      status: probe.ok && before === after ? 'BLOCKED' : 'FAIL',
      actual: probe.ok && before === after
        ? 'Booking served inventory, but the Actuator CB01 counter did not move. It measures a separate registry instance. No outage was started.'
        : 'The baseline observability check did not match its prerequisites. Review the live breaker wiring before fault injection.',
      evidence: [{ request: 'Private CB01 metric', closedGauge: state, successfulBefore: before, successfulAfter: after }, ...observations(probe.stdout)],
    };
  }],
  restore: ['Restore Compose services', 'All seven cms-demo services are healthy using the existing images and volume', async () => {
    const result = await compose(['up', '-d', '--no-build', '--wait'], undefined, 180_000);
    const rows = await health();
    return { ...result, ok: result.ok && rows.every(row => row.state === 'healthy'), evidence: rows };
  }],
};

let active = false;
const staticFiles = new Map([
  ['/', ['index.html', 'text/html; charset=utf-8']],
  ['/center.js', ['center.js', 'text/javascript; charset=utf-8']],
  ['/center.css', ['center.css', 'text/css; charset=utf-8']],
]);
const server = createServer(async (req, res) => {
  res.setHeader('Cache-Control', 'no-store');
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('Content-Security-Policy', "default-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'");
  function json(status, body) {
    res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify(body));
  }
  if (req.headers.host !== address) return json(403, { error: 'Use the local demo center URL.' });
  if (req.method === 'GET' && staticFiles.has(req.url)) {
    const [file, contentType] = staticFiles.get(req.url);
    res.writeHead(200, { 'Content-Type': contentType });
    return res.end(await readFile(new URL('demo-center/' + file, import.meta.url)));
  }
  if (req.method === 'GET' && req.url === '/status') {
    return json(200, { services: await health(), active, scenarios: Object.entries(scenarios)
      .map(([id, [title, expected]]) => ({ id, title, expected })) });
  }
  if (req.method !== 'POST' || req.url?.startsWith('/run/') !== true) return json(404, { error: 'Unknown route.' });
  if (req.headers.origin !== origin || req.headers['x-cms-demo'] !== 'run' || req.headers['content-length'] !== '0') {
    return json(403, { error: 'Use the local page to run a fixed scenario without a request payload.' });
  }
  const id = req.url.slice(5);
  if (!Object.hasOwn(scenarios, id)) return json(404, { error: 'Unknown scenario.' });
  if (active) return json(409, { error: 'A scenario is already running.' });
  active = true;
  const [title, expected, execute] = scenarios[id];
  const startedAt = new Date().toISOString();
  try {
    const result = await execute();
    const status = result.status ?? (result.ok ? 'PASS' : 'FAIL');
    const actual = result.actual ?? (result.ok ? 'All probe assertions and cleanup completed.' : result.failure);
    json(200, { id, title, expected, status, actual, startedAt, finishedAt: new Date().toISOString(),
      evidence: result.evidence ?? observations(result.stdout ?? '') });
  } catch {
    json(200, { id, title, expected, status: 'FAIL', actual: 'Probe or prerequisite unavailable.', startedAt, evidence: [] });
  } finally {
    active = false;
  }
});
server.listen(8099, '127.0.0.1', () => console.log('Technical Demo Center: ' + origin));
