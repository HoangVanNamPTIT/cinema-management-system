import { useRef, useState } from 'react';
import { useNavigate } from 'react-router';
import { authError, register, signIn } from '../api/auth';
import type { Registration } from '../api/auth';
import { useSession } from './session';

export function useAuthForm(action: 'login' | 'register') {
  const navigate = useNavigate();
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
        navigate('/login', { replace: true, state: { registered: true } });
      } else {
        const session = await signIn({ email: values.email, password: values.password });
        setSession(session);
        navigate(session.user.role === 'ADMIN' ? '/admin' : '/account', { replace: true });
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
