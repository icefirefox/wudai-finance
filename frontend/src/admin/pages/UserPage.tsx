import { Alert, Button, Card, Checkbox, DatePicker, Form, Input, InputNumber, Popconfirm, Radio, Space, Switch, Table, Tag } from 'antd';
import dayjs, { type Dayjs } from 'dayjs';
import { useState } from 'react';
import { dateTime, expiryOf } from '../../shared/format';
import { http, query } from '../../shared/http';
import { can, useSession } from '../../shared/session';
import type { Page, Plan } from '../../shared/types';
import { useLoad } from '../../shared/useLoad';
import { FormModal } from '../components/FormModal';
import type { Role, User } from '../types';
import { useRun } from '../useRun';

export default function UserPage() {
  const { me, refresh } = useSession(), run = useRun(), readRoles = can('role:read');
  const [email, setEmail] = useState(''), [page, setPage] = useState({ page: 0, size: 20 }), [editing, setEditing] = useState<{ user: User; what: 'roles' | 'plan' }>();
  const users = useLoad(() => http<Page<User>>('/admin/users' + query({ email, ...page, sort: 'id,desc' })), [email, page]);
  const roles = useLoad(async () => readRoles ? http<Role[]>('/admin/roles') : [], [readRoles]).data ?? [];
  const roleName = (code: string) => roles.find(r => r.code === code)?.name ?? code, setRoles = can('user:role') && roles.length > 0, setPlan = can('user:plan'), user = editing?.user;
  const saved = async (id: number) => { await users.reload(); if (id === me!.id) await refresh(); };
  const toggle = (u: User, enabled: boolean) => run(async () => { await http(`/admin/users/${u.id}/enabled`, 'PUT', { enabled }); await users.reload(); }, enabled ? '已恢复' : '已停用');
  return <Card variant="borderless" title="用户管理" extra={<Input.Search placeholder="按邮箱搜索" allowClear enterButton onSearch={v => { setEmail(v.trim()); setPage({ ...page, page: 0 }); }} style={{ width: 260 }} />}>
    {users.error && <Alert type="error" showIcon title={users.error} style={{ marginBottom: 16 }} />}
    <Table<User> rowKey="id" loading={users.loading} dataSource={users.data?.items} scroll={{ x: 1000 }} pagination={{ current: page.page + 1, pageSize: page.size, total: users.data?.totalElements, showTotal: n => `共 ${n} 人`, showSizeChanger: true, onChange: (p, size) => setPage({ page: p - 1, size }) }} columns={[
      { title: 'ID', dataIndex: 'id', width: 70 },
      { title: '用户', render: (_, u) => <><div>{u.displayName}</div><small style={{ opacity: .65 }}>{u.email}{!u.emailVerified && '（未验证）'}</small></> },
      { title: '角色', dataIndex: 'roles', render: (codes: string[]) => <Space size={4} wrap>{codes.map(c => <Tag key={c} color={c === 'ADMIN' ? 'red' : c === 'USER' ? undefined : 'blue'}>{roleName(c)}</Tag>)}</Space> },
      { title: '套餐', render: (_, u) => u.plan === 'PRO' ? <><Tag color="gold">付费</Tag><small>{u.planExpiresAt ? '至 ' + expiryOf(u.planExpiresAt) : '长期'}</small></> : <Tag>免费</Tag> },
      { title: '提醒额度', dataIndex: 'taskQuota', width: 90, align: 'right' },
      { title: '注册时间', dataIndex: 'createdAt', width: 160, render: dateTime },
      { title: '状态', width: 80, render: (_, u) => {
        const off = !can('user:status') || u.id === me!.id, props = { size: 'small' as const, checked: u.enabled, disabled: off, 'aria-label': '启用 ' + u.displayName };
        return u.enabled && !off ? <Popconfirm title="停用后该用户会立即退出登录，确定停用？" onConfirm={() => toggle(u, false)}><Switch {...props} /></Popconfirm> : <Switch {...props} onChange={v => toggle(u, v)} />;
      } },
      ...(setRoles || setPlan ? [{ title: '操作', width: 160, render: (_: unknown, u: User) => <Space size={0}>{setRoles && <Button type="link" size="small" onClick={() => setEditing({ user: u, what: 'roles' })}>分配角色</Button>}{setPlan && <Button type="link" size="small" onClick={() => setEditing({ user: u, what: 'plan' })}>套餐</Button>}</Space> }] : []),
    ]} />
    {user && editing.what === 'roles' && <FormModal<{ roleCodes: string[] }> title={`分配角色：${user.displayName}`} initial={{ roleCodes: user.roles }} close={() => setEditing(undefined)} submit={async v => { await http(`/admin/users/${user.id}/roles`, 'PUT', v); await saved(user.id); }}>
      <Form.Item name="roleCodes" extra="修改后立即生效。"><Checkbox.Group style={{ display: 'grid', gap: 10 }} options={roles.map(r => ({ value: r.code, label: r.description ? `${r.name}（${r.description}）` : r.name }))} /></Form.Item></FormModal>}
    {user && editing.what === 'plan' && <FormModal<{ plan: Plan; expires: Dayjs | null; extraTaskQuota: number }> title={`调整套餐：${user.displayName}`} close={() => setEditing(undefined)}
      initial={{ plan: user.plan, expires: user.planExpiresAt ? dayjs(expiryOf(user.planExpiresAt)) : null, extraTaskQuota: user.extraTaskQuota }}
      submit={async v => { await http(`/admin/users/${user.id}/plan`, 'PUT', { plan: v.plan, expiresAt: v.plan === 'PRO' && v.expires ? v.expires.format('YYYY-MM-DD') + 'T23:59:59Z' : null, extraTaskQuota: v.extraTaskQuota ?? 0 }); await saved(user.id); }}>
      <Form.Item name="plan" label="套餐"><Radio.Group options={[{ value: 'FREE', label: '免费' }, { value: 'PRO', label: '付费' }]} /></Form.Item>
      <Form.Item noStyle dependencies={['plan']}>{({ getFieldValue }) => getFieldValue('plan') === 'PRO' && <Form.Item name="expires" label="到期日" extra="留空为长期有效"><DatePicker style={{ width: '100%' }} /></Form.Item>}</Form.Item>
      <Form.Item name="extraTaskQuota" label="额外提醒数量" extra="在套餐额度之外单独增加"><InputNumber min={0} max={1000} precision={0} style={{ width: '100%' }} /></Form.Item></FormModal>}
  </Card>;
}
