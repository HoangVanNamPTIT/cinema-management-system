import { Button, ConfigProvider } from 'antd';
import type { ReactNode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Link, Navigate, Route, Routes } from 'react-router';
import { AuthPage } from './auth/AuthPage';
import { SessionProvider, useSession } from './auth/session';
import './styles.css';

function Protected({ admin, children }: { admin?: boolean; children: ReactNode }) {
  const { session } = useSession();
  if (!session || session.expiresAt <= Date.now()) return <Navigate to="/login" replace />;
  if (admin && session.user.role !== 'ADMIN') return <Navigate to="/account" replace />;
  return children;
}

function Account({ admin }: { admin?: boolean }) {
  const { session, setSession } = useSession();
  return (
    <section className="auth-card">
      <h1>{admin ? 'Administration' : 'Your account'}</h1>
      <p>Signed in as {session?.user.fullName}.</p>
      <Button onClick={() => setSession(null)}>Sign out</Button>
    </section>
  );
}

function App() {
  const { session } = useSession();
  const home = session ? (session.user.role === 'ADMIN' ? '/admin' : '/account') : '/login';
  return (
    <>
      <header><Link to={home}>Cinema Management System</Link></header>
      <main>
        <Routes>
          <Route path="/" element={<Navigate to={home} replace />} />
          <Route path="/login" element={session ? <Navigate to={home} replace /> : <AuthPage key="login" action="login" />} />
          <Route path="/register" element={session ? <Navigate to={home} replace /> : <AuthPage key="register" action="register" />} />
          <Route path="/account" element={<Protected><Account /></Protected>} />
          <Route path="/admin" element={<Protected admin><Account admin /></Protected>} />
          <Route path="*" element={<section className="auth-card"><h1>Page not found</h1><Link to={home}>Go home</Link></section>} />
        </Routes>
      </main>
    </>
  );
}

createRoot(document.getElementById('root')!).render(
  <ConfigProvider theme={{ token: { colorPrimary: '#244842', borderRadius: 8 } }}>
    <BrowserRouter><SessionProvider><App /></SessionProvider></BrowserRouter>
  </ConfigProvider>,
);
