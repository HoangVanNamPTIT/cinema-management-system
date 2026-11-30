import { Alert, Button, Form, Input } from 'antd';
import { Link, useLocation } from 'react-router';
import type { Registration } from '../api/auth';
import { useAuthForm } from './useAuthForm';

export function AuthPage({ action }: { action: 'login' | 'register' }) {
  const { error, pending, submit } = useAuthForm(action);
  const location = useLocation();
  const registration = action === 'register';
  const heading = registration ? 'Create your account' : 'Sign in';

  return (
    <section className="auth-card" aria-labelledby="auth-title">
      <h1 id="auth-title">{heading}</h1>
      {!registration && location.state?.registered === true && (
        <Alert type="success" title="Account created. You can now sign in." showIcon />
      )}
      {error && <Alert type="error" title={error} showIcon />}
      <Form<Registration> layout="vertical" requiredMark={false} onFinish={submit} disabled={pending}>
        {registration && (
          <Form.Item label="Full name" name="fullName" rules={[{ required: true, whitespace: true }]}>
            <Input autoComplete="name" />
          </Form.Item>
        )}
        <Form.Item label="Email" name="email" rules={[{ required: true, whitespace: true }]}>
          <Input inputMode="email" autoComplete="email" />
        </Form.Item>
        <Form.Item label="Password" name="password" rules={[{ required: true }]}>
          <Input.Password autoComplete={registration ? 'new-password' : 'current-password'} />
        </Form.Item>
        {registration && (
          <Form.Item label="Phone number (optional)" name="phoneNumber">
            <Input type="tel" autoComplete="tel" />
          </Form.Item>
        )}
        <Button type="primary" htmlType="submit" loading={pending} block>
          {registration ? 'Create account' : 'Sign in'}
        </Button>
      </Form>
      {pending ? null : registration ? <Link to="/login" state={location.state}>Already have an account? Sign in</Link>
        : <Link to="/register" state={location.state}>Create an account</Link>}
    </section>
  );
}
