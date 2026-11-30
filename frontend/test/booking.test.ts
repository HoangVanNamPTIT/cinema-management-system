import assert from 'node:assert/strict';
import test from 'node:test';
import { bookingBody } from '../src/api/booking.ts';

test('create uses exact numeric int64 lexemes in JSON', () => {
  assert.equal(bookingBody('9223372036854775807', ['9007199254740993', '1']),
    '{"showtimeId":9223372036854775807,"seatIds":[9007199254740993,1]}');
});

test('create rejects invalid IDs and selection sizes', () => {
  assert.throws(() => bookingBody('1', []));
  assert.throws(() => bookingBody('1', ['1', '1']));
  assert.throws(() => bookingBody('1', ['1', '2', '3', '4', '5', '6', '7']));
  assert.throws(() => bookingBody('9223372036854775808', ['1']));
  assert.throws(() => bookingBody('1', ['1,2']));
});
