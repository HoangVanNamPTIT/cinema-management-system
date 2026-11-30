import { Button } from 'antd';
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
        <Button onClick={() => setSession(null)}>Sign out</Button>
      </aside>
      <section className={styles.content}><Outlet /></section>
    </div>
  );
}


export function AdminHome() {
  return <>
    <h1>Administration</h1>
    <div className={styles.dashboard}>
      <section><h2>Cinema operations</h2>
        {adminSections.slice(0, 4).map(([path, title]) => <Link key={path} to={path}>{title}</Link>)}
      </section>
      <section><h2>Customer activity</h2>
        {adminSections.slice(4).map(([path, title]) => <Link key={path} to={path}>{title}</Link>)}
      </section>
    </div>
  </>;
}
