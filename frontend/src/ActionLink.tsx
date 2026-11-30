import { Button } from 'antd';
import type { ReactNode } from 'react';
import { useHref, useLinkClickHandler } from 'react-router';
import type { To } from 'react-router';

export function ActionLink({ to, primary, children }: { to: To; primary?: boolean; children: ReactNode }) {
  const href = useHref(to);
  const navigate = useLinkClickHandler<HTMLElement>(to);
  return <Button href={href} onClick={navigate} type={primary ? 'primary' : 'default'}>{children}</Button>;
}
