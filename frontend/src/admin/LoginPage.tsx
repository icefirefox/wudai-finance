import { LockOutlined, MailOutlined } from '@ant-design/icons';
import { Alert, Button, Card, Flex, Form, Input, Typography } from 'antd';
import { useState } from 'react';
import { useSession } from '../shared/session';

/** 未登录时在原地址显示，登录后即回到原页面。 */
export function LoginPage() {
  const login = useSession(s => s.login), [busy, setBusy] = useState(false), [error, setError] = useState('');
  return <div className="login"><Card style={{ width: 'min(400px, 100%)' }} styles={{ body: { padding: 32 } }}>
    <Flex align="center" justify="center" gap={12} style={{ marginBottom: 28 }}><img src="/favicon.svg" alt="" width="34" height="34" /><Typography.Title level={4} style={{ margin: 0 }}>无待金融管理后台</Typography.Title></Flex>
    <Form size="large" onFinish={async (f: { email: string; password: string }) => {
      setBusy(true);
      setError('');
      try { await login(f.email, f.password); } catch (e) { setError((e as Error).message); setBusy(false); }
    }}>
      <Form.Item name="email" rules={[{ required: true, message: '请填写邮箱' }]}><Input prefix={<MailOutlined />} placeholder="邮箱" autoComplete="email" aria-label="邮箱" /></Form.Item>
      <Form.Item name="password" rules={[{ required: true, message: '请填写密码' }]}><Input.Password prefix={<LockOutlined />} placeholder="密码" autoComplete="current-password" aria-label="密码" /></Form.Item>
      {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 24 }} />}
      <Button type="primary" htmlType="submit" block loading={busy}>登录</Button>
    </Form>
  </Card></div>;
}
