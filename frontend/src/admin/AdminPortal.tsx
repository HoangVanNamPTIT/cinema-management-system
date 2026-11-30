import { Link, NavLink, Outlet } from 'react-router';
import { useSession } from '../auth/session';
import styles from './admin.module.css';

export const adminSections = [
  ['movies', 'Movies'], ['genres', 'Genres'], ['rooms', 'Rooms'], ['showtimes', 'Showtimes'],
  ['users', 'Users'], ['orders', 'Orders'], ['payments', 'Payments'],
] as const;

export function AdminPortal() {
  const { setSession } = useSession();
  return (
    <div className={styles.portal}>
      <aside className={styles.sidebar}>
        <Link className={styles.title} to="/admin">Administration</Link>
        <nav aria-label="Administration">
          {adminSections.map(([path, title]) => <NavLink key={path} to={path}>{title}</NavLink>)}
        </nav>
        <button type="button" onClick={() => setSession(null)}>Sign out</button>
      </aside>
      <section className={styles.content}><Outlet /></section>
    </div>
  );
}
