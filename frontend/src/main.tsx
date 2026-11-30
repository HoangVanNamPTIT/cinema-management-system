import { ConfigProvider } from 'antd';
import type { ReactNode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Link, Navigate, Route, Routes, useLocation } from 'react-router';
import { AuthPage } from './auth/AuthPage';
import { SessionProvider, useSession } from './auth/session';
import { requestedBookingPath } from './auth/useAuthForm';
import { CatalogPage } from './catalog/CatalogPage';
import { MoviePage } from './catalog/MoviePage';
import { BookingPage } from './booking/BookingPage';
import { BookingAttempts } from './booking/attempts';
import { PaymentPage } from './payment/PaymentPage';
import { OrderPage, OrdersPage, ProfilePage } from './account/AccountPages';
import { AdminHome, AdminPortal } from './admin/AdminPortal';
import { MovieAdminEditor, MoviesAdmin } from './admin/MoviesAdmin';
import { GenresAdmin } from './admin/GenresAdmin';
import { RoomsAdmin } from './admin/RoomsAdmin';
import { ShowtimesAdmin } from './admin/ShowtimesAdmin';
import { ConfirmedOrdersAdmin, OrderAdminDetail, OrdersAdmin, PaymentAdminDetail, PaymentsAdmin, UsersAdmin } from './admin/MonitoringPages';
import './styles.css';

function Protected({ admin, booking, children }: { admin?: boolean; booking?: boolean; children: ReactNode }) {
  const { session } = useSession();
  const { pathname } = useLocation();
  if (!session || session.expiresAt <= Date.now()) {
    return <Navigate to="/login" replace state={booking || admin ? { bookingPath: pathname } : undefined} />;
  }
  if (admin && session.user.role !== 'ADMIN') return <Navigate to="/account" replace />;
  return children;
}

function App() {
  const { session } = useSession();
  const home = session ? (session.user.role === 'ADMIN' ? '/admin' : '/account') : '/login';
  const afterAuth = requestedBookingPath(useLocation().state) ?? home;
  return (
    <>
      <header className="site-header">
        <Link to="/movies"><span aria-hidden="true">◈</span> Frame Cinema</Link>
        <nav aria-label="Main navigation">
          <Link to="/movies">Movies</Link>
          {session ? <>
            <Link to="/orders">Orders</Link>
            <Link to="/account">Profile</Link>
            {session.user.role === 'ADMIN' && <Link to="/admin">Administration</Link>}
          </> : <Link to="/login">Sign in</Link>}
        </nav>
      </header>
      <main>
        <Routes>
          <Route path="/" element={<Navigate to="/movies" replace />} />
          <Route path="/movies" element={<CatalogPage />} />
          <Route path="/movies/:movieId" element={<MoviePage />} />
          <Route path="/showtimes/:showtimeId/seats" element={<Protected booking><BookingPage /></Protected>} />
          <Route path="/orders/:orderId/payment" element={<Protected booking><PaymentPage /></Protected>} />
          <Route path="/orders" element={<Protected booking><OrdersPage /></Protected>} />
          <Route path="/orders/:orderId" element={<Protected booking><OrderPage /></Protected>} />
          <Route path="/login" element={session ? <Navigate to={afterAuth} replace /> : <AuthPage key="login" action="login" />} />
          <Route path="/register" element={session ? <Navigate to={afterAuth} replace /> : <AuthPage key="register" action="register" />} />
          <Route path="/account" element={<Protected booking><ProfilePage /></Protected>} />
          <Route path="/admin" element={<Protected admin><AdminPortal /></Protected>}>
            <Route index element={<AdminHome />} />
            <Route path="movies" element={<MoviesAdmin />} />
            <Route path="movies/new" element={<MovieAdminEditor />} />
            <Route path="movies/:movieId" element={<MovieAdminEditor />} />
            <Route path="genres" element={<GenresAdmin />} />
            <Route path="rooms" element={<RoomsAdmin />} />
            <Route path="showtimes" element={<ShowtimesAdmin />} />
            <Route path="showtimes/:showtimeId/confirmed-orders" element={<ConfirmedOrdersAdmin />} />
            <Route path="users" element={<UsersAdmin />} />
            <Route path="orders" element={<OrdersAdmin />} />
            <Route path="orders/:orderId" element={<OrderAdminDetail />} />
            <Route path="payments" element={<PaymentsAdmin />} />
            <Route path="payments/:transactionId" element={<PaymentAdminDetail />} />
            <Route path="*" element={<><h1>Page not found</h1><Link to="/admin">Administration home</Link></>} />
          </Route>
          <Route path="*" element={<section className="auth-card"><h1>Page not found</h1><Link to={home}>Go home</Link></section>} />
        </Routes>
      </main>
    </>
  );
}

createRoot(document.getElementById('root')!).render(
  <ConfigProvider theme={{ token: { colorPrimary: '#8b4533', borderRadius: 8, controlHeight: 36 } }}>
    <BrowserRouter><SessionProvider><BookingAttempts><App /></BookingAttempts></SessionProvider></BrowserRouter>
  </ConfigProvider>,
);
