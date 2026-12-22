import { PlusOutlined } from '@ant-design/icons';
import { Alert, Button, Card, Form, Input, Space, Table, Tag, Tree } from 'antd';
import { useState } from 'react';
import { http } from '../../shared/http';
import { can, useSession } from '../../shared/session';
import { useLoad } from '../../shared/useLoad';
import { ActionButton } from '../components/ActionButton';
import { FormModal } from '../components/FormModal';
import type { Area, Menu, Role } from '../types';

interface Node { key: string; title: string; disabled?: boolean; selectable: false; children?: Node[] }

/** 两个界面、目录、菜单、操作四级勾选树；操作的 key 是权限码。自己没有的操作不能授予，保持原状。 */
function ActionTree({ menus, value = [], onChange, disabled }: { menus: Menu[]; value?: string[]; onChange?: (v: string[]) => void; disabled?: boolean }) {
  const node = (m: Menu): Node => ({ key: 'menu-' + m.id, title: m.name, selectable: false, children: [...m.actions.map(a => ({ key: a.code, title: a.name, selectable: false as const, disabled: !can(a.code) })), ...m.children.map(node)] });
  const area = (a: Area, title: string): Node => ({ key: 'area-' + a, title, selectable: false, children: menus.filter(m => m.area === a).map(node) });
  return <div style={{ maxHeight: 340, overflow: 'auto' }}><Tree checkable defaultExpandAll disabled={disabled} treeData={[area('SITE', '用户端'), area('ADMIN', '管理后台')]} checkedKeys={value} onCheck={keys => {
    const picked = (keys as string[]).filter(k => k.includes(':') && can(k));
    onChange?.([...picked, ...value.filter(k => !can(k))]);
  }} /></div>;
}

export default function RolePage() {
  const { data, error, loading, reload } = useLoad(() => Promise.all([http<Role[]>('/admin/roles'), http<Menu[]>('/admin/menus')]), []), refresh = useSession(s => s.refresh), manage = can('role:manage');
  const [editing, setEditing] = useState<Role | 'new'>(), [roles, menus] = data ?? [];
  const total = menus?.flatMap(m => [m, ...m.children]).reduce((n, m) => n + m.actions.length, 0), role = editing === 'new' ? undefined : editing;
  return <Card variant="borderless" title="角色管理" extra={manage && <Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing('new')}>新建角色</Button>}>
    {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
    <Table<Role> rowKey="code" loading={loading} dataSource={roles} pagination={false} scroll={{ x: 720 }} columns={[
      { title: '角色', render: (_, r) => <Space>{r.name}{r.builtin && <Tag>内置</Tag>}</Space> }, { title: '编码', dataIndex: 'code' }, { title: '说明', dataIndex: 'description' }, { title: '操作权限', width: 110, render: (_, r) => `${r.actions.length} / ${total}` },
      { title: '操作', width: 150, render: (_, r) => <Space size={0}><Button type="link" size="small" onClick={() => setEditing(r)}>{manage ? '授权' : '查看'}</Button>{manage && !r.builtin && <ActionButton type="link" size="small" danger confirm="确定删除这个角色？" done="已删除" action={async () => { await http('/admin/roles/' + r.code, 'DELETE'); await reload(); }}>删除</ActionButton>}</Space> },
    ]} />
    {editing && menus && <FormModal<{ code: string; name: string; description: string; actions: string[] }> title={role ? `角色授权：${role.name}` : '新建角色'} width={640} readOnly={!manage} close={() => setEditing(undefined)}
      initial={role ? { name: role.name, description: role.description ?? '', actions: role.actions } : { description: '', actions: [] }}
      submit={async v => { await (role ? http('/admin/roles/' + role.code, 'PUT', v) : http('/admin/roles', 'POST', v)); await Promise.all([reload(), refresh()]); }}>
      {!role && <Form.Item name="code" label="编码" rules={[{ required: true, message: '请填写编码' }, { pattern: /^[A-Z][A-Z0-9_]{1,49}$/, message: '大写字母、数字或下划线，以字母开头' }]}><Input placeholder="例如 ANALYST" /></Form.Item>}
      <Form.Item name="name" label="名称" rules={[{ required: true, whitespace: true, message: '请填写名称' }]}><Input maxLength={100} /></Form.Item>
      <Form.Item name="description" label="说明"><Input maxLength={500} /></Form.Item>
      <Form.Item name="actions" label="可用操作" extra={role?.code === 'ADMIN' ? '管理员始终拥有全部操作，不能修改。' : '灰色的操作是你自己没有的，不能授予。'}><ActionTree menus={menus} disabled={!manage || role?.code === 'ADMIN'} /></Form.Item></FormModal>}
  </Card>;
}
