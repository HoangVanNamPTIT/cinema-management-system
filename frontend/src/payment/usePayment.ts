import { useEffect, useRef, useState } from 'react';
import { paymentProblem, readPaymentOrder, sendPayment } from '../api/payment';
import type { Outcome, PaymentOrder } from '../api/payment';
import { canStart, matchingTerminal, parseRecovery } from './recovery';
import type { Recovery } from './recovery';

export function usePayment(id: string, owner: string, token: string, fromReceipt: boolean) {
  const storageKey = `cms.payment:${owner}:${id}`;
  const [recovery, setRecovery] = useState(() => {
    try { return parseRecovery(sessionStorage.getItem(storageKey)); }
    catch { return 'lost' as const; }
  });
  const current = useRef(recovery);
  const [order, setOrder] = useState<PaymentOrder>();
  const [readError, setReadError] = useState('');
  const [notice, setNotice] = useState('');
  const [round, setRound] = useState(0);
  const [checking, setChecking] = useState(true);
  const [sending, setSending] = useState(false);
  const active = useRef(false);
  const live = useRef(true);
  useEffect(() => {
    live.current = true;
    return () => { live.current = false; };
  }, []);

  function save(value: Recovery) {
    sessionStorage.setItem(storageKey, JSON.stringify(value));
    current.current = value;
    setRecovery(value);
  }

  useEffect(() => {
    const controller = new AbortController();
    const deadline = performance.now() + 30_000;
    let timer: number | undefined;
    setChecking(true);
    const timeout = window.setTimeout(() => {
      controller.abort();
      setChecking(false);
    }, 30_000);
    async function observe() {
      let repeat = true;
      try {
        const data = await readPaymentOrder(id, token, controller.signal);
        if (controller.signal.aborted) return;
        setOrder(data);
        setReadError('');
        const prior = current.current;
        if (prior && prior !== 'lost' && !prior.settled && matchingTerminal(prior, data.latestPaymentAttempt)) {
          const resolved = { ...prior, settled: true, attemptId: data.latestPaymentAttempt?.id };
          try {
            sessionStorage.setItem(storageKey, JSON.stringify(resolved));
            current.current = resolved;
            setRecovery(resolved);
            setNotice('');
          } catch {
            setNotice('The saved recovery context could not be updated.');
          }
        }
        const context = current.current;
        repeat = data.status === 'PAYMENT_PROCESSING' || data.latestPaymentAttempt?.status === 'PROCESSING'
          || (data.status === 'PENDING_PAYMENT' && (context === 'lost' || !!context && !context.settled));
      } catch (error) {
        if (controller.signal.aborted) return;
        const unavailable = paymentProblem(error) === 'BK_ORDER_NOT_FOUND';
        setReadError(unavailable ? 'Order not found.' : 'The current payment status could not be checked.');
        repeat = !unavailable;
      }
      if (repeat && performance.now() + 5000 < deadline) timer = window.setTimeout(observe, 5000);
      else {
        window.clearTimeout(timeout);
        setChecking(false);
      }
    }
    void observe();
    return () => {
      controller.abort();
      window.clearTimeout(timer);
      window.clearTimeout(timeout);
    };
  }, [id, token, storageKey, round]);

  async function submit(outcome?: Outcome) {
    if (active.current || !order) return;
    const prior = current.current;
    let request: Recovery;
    if (outcome) {
      if (readError || !canStart(order, prior, fromReceipt, Date.now())) return;
      request = { key: crypto.randomUUID(), outcome, settled: false };
    } else {
      if (!prior || prior === 'lost' || prior.settled) return;
      request = prior;
    }
    try { save(request); }
    catch {
      setNotice('Recovery context could not be saved. The payment request was not sent.');
      return;
    }
    active.current = true;
    setSending(true);
    setNotice('');
    try {
      const attempt = await sendPayment(id, token, request.key, request.outcome);
      if (live.current && current.current !== 'lost' && current.current?.key === request.key
          && !current.current.settled) save({ ...request, attemptId: attempt.id });
    } catch {
      if (live.current) setNotice('The payment outcome is unknown. Check the order or retry the same request.');
    } finally {
      active.current = false;
      if (live.current) {
        setSending(false);
        setRound(value => value + 1);
      }
    }
  }

  return { order, recovery, readError, notice, checking, sending, submit,
    check: () => setRound(value => value + 1) };
}
