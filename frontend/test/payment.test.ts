import assert from 'node:assert/strict';
import test from 'node:test';
import { canStart, matchingTerminal, parseRecovery } from '../src/payment/recovery.ts';
import type { Recovery } from '../src/payment/recovery.ts';
import type { PaymentOrder } from '../src/api/payment.ts';

const key = '11111111-1111-1111-1111-111111111111';
const before = '22222222-2222-2222-2222-222222222222';
const after = '33333333-3333-3333-3333-333333333333';
const pending: Recovery = { key, outcome: 'SUCCESS', settled: false };
const order: PaymentOrder = {
  id: 1, showtimeId: 1, status: 'PENDING_PAYMENT', totalAmount: 100, movieTitle: 'Film', roomName: 'Room',
  expiresAt: '2030-01-01T00:05:00Z', showtimeStart: '2030-01-01T00:30:00Z', seats: [],
  latestPaymentAttempt: { id: before, status: 'FAILED' },
};

test('an older failure or absence does not resolve a submitted request', () => {
  assert.equal(matchingTerminal(pending, order.latestPaymentAttempt), false);
  assert.equal(matchingTerminal(pending, null), false);
  assert.equal(matchingTerminal(pending, { id: after, status: 'PROCESSING' }), false);
  assert.equal(matchingTerminal(pending, { id: after, status: 'FAILED' }), false);
  assert.equal(matchingTerminal({ ...pending, attemptId: key }, { id: after, status: 'FAILED' }), false);
});

test('only a settled failure permits explicit retry before the server cutoff', () => {
  const failed = { ...order, latestPaymentAttempt: { id: after, status: 'FAILED' as const } };
  const settled = { ...pending, settled: true, attemptId: after };
  assert.equal(canStart(failed, pending, true, 0), false);
  assert.equal(canStart(failed, settled, false, 0), true);
  assert.equal(canStart(failed, settled, false, Date.parse(order.expiresAt)), false);
  assert.equal(canStart(failed, 'lost', true, 0), false);
  assert.equal(canStart(order, null, false, 0), false);
  assert.equal(canStart({ ...order, latestPaymentAttempt: null }, null, true, 0), true);
});

test('corrupt context is unknown rather than a fresh request', () => {
  assert.equal(parseRecovery(null), null);
  assert.equal(parseRecovery('{}'), 'lost');
  assert.deepEqual(parseRecovery(JSON.stringify(pending)), pending);
});
