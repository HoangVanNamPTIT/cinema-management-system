import axios from 'axios';
import { parseApiJson } from './json.ts';

export type Role = 'CUSTOMER' | 'ADMIN';
type Credentials = { email: string; password: string };
export type Registration = Credentials & { fullName: string; phoneNumber?: string };
export type Session = {
  accessToken: string;
  expiresAt: number;
  user: { id: string; email: string; fullName: string; role: Role };
};

const auth = axios.create({ baseURL: '/api/v1/auth', timeout: 10_000, allowAbsoluteUrls: false,
  transformResponse: [(body: string) => body ? parseApiJson(body) : undefined] });

export async function signIn(credentials: Credentials): Promise<Session> {
  const { data } = await auth.post<unknown>('/login', credentials);
  return toSession(data);
}

export async function register(registration: Registration): Promise<void> {
  await auth.post('/register', registration);
}

export function toSession(data: unknown, now = Date.now()): Session {
  if (!isObject(data) || !isObject(data.user) || data.tokenType !== 'Bearer'
      || typeof data.accessToken !== 'string' || data.accessToken.length === 0 || data.expiresIn !== 1800) {
    throw new Error('Invalid login response.');
  }
  const { id, email, fullName, role } = data.user;
  if ((typeof id !== 'bigint' && (typeof id !== 'number' || !Number.isSafeInteger(id)))
      || id <= 0 || id > 9_223_372_036_854_775_807n || typeof email !== 'string'
      || typeof fullName !== 'string' || (role !== 'CUSTOMER' && role !== 'ADMIN')) {
    throw new Error('Invalid login identity.');
  }
  return { accessToken: data.accessToken, expiresAt: now + data.expiresIn * 1000,
    user: { id: String(id), email, fullName, role } };
}

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

export function authError(error: unknown, action: 'login' | 'register'): string {
  const status = axios.isAxiosError(error) ? error.response?.status : undefined;
  if (action === 'login' && status === 401) return 'Email or password is incorrect.';
  if (action === 'register' && status === 409) return 'That email is already registered.';
  if (status === 400 || status === 422) return 'Check the details you entered and try again.';
  return 'The request could not be completed. Please try again.';
}
