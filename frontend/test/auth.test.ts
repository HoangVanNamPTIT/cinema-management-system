import assert from 'node:assert/strict';
import test from 'node:test';
import { toSession } from '../src/api/auth.ts';
import { parseApiJson } from '../src/api/json.ts';

const login = '{"accessToken":"fixture","tokenType":"Bearer","expiresIn":1800,'
  + '"user":{"id":9223372036854775807,"email":"fixture@example.invalid","fullName":"Fixture","role":"CUSTOMER"}}';

test('login preserves a signed int64 identity from the wire and derives expiry', () => {
  const session = toSession(parseApiJson(login), 1_000);
  assert.equal(session.user.id, '9223372036854775807');
  assert.equal(session.expiresAt, 1_801_000);
});

test('login rejects incompatible identity, role and token metadata', () => {
  assert.throws(() => toSession(parseApiJson(login.replace('9223372036854775807', '9223372036854775808'))));
  assert.throws(() => toSession(parseApiJson(login.replace('"CUSTOMER"', '"OTHER"'))));
  assert.throws(() => toSession(parseApiJson(login.replace('"Bearer"', '"Other"'))));
});
