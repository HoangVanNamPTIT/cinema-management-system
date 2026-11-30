import { useRef, useState } from 'react';
import { useLocation, useNavigate } from 'react-router';
import { authError, register, signIn } from '../api/auth';
import type { Registration } from '../api/auth';
import { useSession } from './session';

export function requestedBookingPath(state: unknown) {
  const target = typeof state === 'object' && state !== null && 'bookingPath' in state ? state.bookingPath : undefined;
  return typeof target === 'string' && /^\/(?:account|showtimes\/[1-9]\d{0,18}\/seats|orders(?:\/[1-9]\d{0,18}(?:\/payment)?)?|admin(?:\/(?:movies(?:\/(?:new|[1-9]\d{0,18}))?|genres|rooms|showtimes(?:\/[1-9]\d{0,18}\/confirmed-orders)?|users|orders(?:\/[1-9]\d{0,18})?|payments(?:\/[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})?))?)$/.test(target)
    ? target : undefined;
}

export function useAuthForm(action: 'login' | 'register') {
  const navigate = useNavigate();
  const bookingPath = requestedBookingPath(useLocation().state);
  const { setSession } = useSession();
  const inFlight = useRef(false);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState('');

  async function submit(values: Registration) {
    if (inFlight.current) return;
    inFlight.current = true;
    setPending(true);
    setError('');
    try {
      if (action === 'register') {
        const { email, password, fullName, phoneNumber } = values;
        await register({ email, password, fullName, ...(phoneNumber ? { phoneNumber } : {}) });
        navigate('/login', { replace: true, state: { registered: true, bookingPath } });
      } else {
        const session = await signIn({ email: values.email, password: values.password });
        setSession(session);
        navigate(bookingPath ?? (session.user.role === 'ADMIN' ? '/admin' : '/account'), { replace: true });
      }
    } catch (failure) {
      setError(authError(failure, action));
    } finally {
      inFlight.current = false;
      setPending(false);
    }
  }

  return { error, pending, submit };
}
