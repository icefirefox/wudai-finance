import { PlusOutlined } from '@ant-design/icons';
import { Alert, Button, Card, Form, Input, InputNumber, Segmented, Select, Space, Switch, Table, Tag } from 'antd';
import { type ReactNode, useState } from 'react';
import { http } from '../../shared/http';
import { can, useSession } from '../../shared/session';
import { SITE_PAGES } from '../../shared/sitePages';
import { useLoad } from '../../shared/useLoad';
import { ActionButton } from '../components/ActionButton';
import { FormModal } from '../components/FormModal';
import { MENU_ICONS, MenuIcon } from '../icons';
import { isExternal, PAGES, toRoute } from '../pages';
import type { Action, Area, Menu } from '../types';

/** 表格的一行：目录、菜单或菜单下的操作。 */
interface Row { key: string; menu: Menu; action?: Action; children?: Row[] }
const toRow = (menu: Menu): Row => {
  const children = [...menu.actions.map(action => ({ key: 'action-' + action.id, menu, action })), ...menu.children.map(toRow)];
  return { key: 'menu-' + menu.id, menu, children: children.length ? children : undefined };
};
const developed = (m: Menu) => isExternal(m.path!) || (m.area === 'ADMIN' ? Object.hasOwn(PAGES, toRoute(m.path!)) : (SITE_PAGES as readonly string[]).includes(m.path!));
const typeTag = ({ menu, action }: Row): ReactNode => action ? <Tag>操作</Tag> : !menu.path ? <Tag color="gold">目录</Tag> : isExternal(menu.path) ? <Tag color="cyan">外部链接</Tag> : <Tag color="blue">菜单</Tag>;

type Editing = { kind: 'menu'; menu?: Menu; parentId?: number } | { kind: 'action'; menu: Menu; action?: Action };

export default function MenuPage() {
  const { data, error, loading, reload } = useLoad(() => http<Menu[]>('/admin/menus'), []), refresh = useSession(s => s.refresh), manage = can('menu:manage');
  const [area, setArea] = useState<Area>('ADMIN'), [editing, setEditing] = useState<Editing>();
  const menus = data?.filter(m => m.area === area) ?? [], menu = editing?.menu, action = editing?.kind === 'action' ? editing.action : undefined;
  const changed = async () => { await Promise.all([reload(), refresh()]); };
  const remove = (path: string, confirm: string) => <ActionButton type="link" size="small" danger confirm={confirm} done="已删除" action={async () => { await http(path, 'DELETE'); await changed(); }}>删除</ActionButton>;
  return <Card variant="borderless" title="菜单管理" extra={<Space wrap><Segmented options={[{ value: 'ADMIN', label: '管理后台' }, { value: 'SITE', label: '用户端' }]} value={area} onChange={v => setArea(v as Area)} />{manage && <Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing({ kind: 'menu' })}>新建菜单</Button>}</Space>}>
    {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
    {data && <Table<Row> key={area} rowKey="key" size="middle" loading={loading} dataSource={menus.map(toRow)} pagination={false} scroll={{ x: 900 }} expandable={{ defaultExpandedRowKeys: menus.filter(m => !m.path).map(m => 'menu-' + m.id) }} columns={[
      { title: '名称', render: (_, r) => <Space size={6}>{!r.action && <MenuIcon name={r.menu.icon} />}{r.action?.name ?? r.menu.name}</Space> },
      { title: '类型', width: 110, render: (_, r) => typeTag(r) },
      { title: '地址或权限码', render: (_, r) => r.action ? <code>{r.action.code}</code> : r.menu.path ?? '–' },
      { title: '排序', width: 70, render: (_, r) => r.action ? '' : r.menu.sortOrder },
      { title: '状态', width: 120, render: (_, r) => r.action ? '' : !r.menu.visible ? <Tag>已隐藏</Tag> : r.menu.path && !developed(r.menu) ? <Tag color="warning">页面未开发</Tag> : <Tag color="success">显示</Tag> },
      ...(manage ? [{ title: '操作', width: 210, render: (_: unknown, { menu: m, action: a }: Row) => a
        ? <Space size={0}><Button type="link" size="small" onClick={() => setEditing({ kind: 'action', menu: m, action: a })}>改名</Button>{!a.builtin && remove('/admin/actions/' + a.id, '删除后会从所有角色中移除，确定删除？')}</Space>
        : <Space size={0}>{m.path ? <Button type="link" size="small" onClick={() => setEditing({ kind: 'action', menu: m })}>加操作</Button> : <Button type="link" size="small" onClick={() => setEditing({ kind: 'menu', parentId: m.id })}>加菜单</Button>}
          <Button type="link" size="small" onClick={() => setEditing({ kind: 'menu', menu: m })}>修改</Button>{!m.builtin && remove('/admin/menus/' + m.id, '确定删除这个菜单？')}</Space> }] : []),
    ]} />}
    {editing?.kind === 'menu' && <FormModal<{ name: string; parentId?: number; path?: string; icon?: string; sortOrder: number; visible: boolean }> title={menu ? `修改菜单：${menu.name}` : '新建菜单'} close={() => setEditing(undefined)}
      initial={menu ? { name: menu.name, parentId: menu.parentId ?? undefined, path: menu.path ?? '', icon: menu.icon ?? undefined, sortOrder: menu.sortOrder, visible: menu.visible } : { parentId: editing.parentId, path: '', sortOrder: 100, visible: true }}
      submit={async v => { const body = { ...v, area, parentId: v.parentId ?? null, icon: v.icon ?? null }; await (menu ? http('/admin/menus/' + menu.id, 'PUT', body) : http('/admin/menus', 'POST', body)); await changed(); }}>
      <Form.Item name="name" label="名称" rules={[{ required: true, whitespace: true, message: '请填写名称' }]}><Input maxLength={50} /></Form.Item>
      <Form.Item name="parentId" label="上级目录"><Select allowClear placeholder="无（第一级）" options={menus.filter(m => !m.path && m.id !== menu?.id).map(m => ({ value: m.id, label: m.name }))} /></Form.Item>
      <Form.Item name="path" label="地址" extra={menu?.builtin ? '内置菜单的地址不能修改。' : `目录留空；页面填${area === 'ADMIN' ? ' /admin/reports' : ' /reports'} 这样的地址，外部链接填 https:// 开头的网址。`}><Input disabled={menu?.builtin} maxLength={500} /></Form.Item>
      {area === 'ADMIN' && <Form.Item name="icon" label="图标"><Select allowClear showSearch placeholder="选择图标" options={Object.keys(MENU_ICONS).map(n => ({ value: n, label: <Space><MenuIcon name={n} />{n.replace('Outlined', '')}</Space> }))} /></Form.Item>}
      <Space size={32}><Form.Item name="sortOrder" label="排序" extra="小的在前" rules={[{ required: true, message: '请填写排序' }]}><InputNumber precision={0} /></Form.Item><Form.Item name="visible" label="在导航中显示" valuePropName="checked"><Switch /></Form.Item></Space>
      {!menu && <Alert type="info" showIcon title="创建后请为菜单添加操作，再到角色管理中授权。拥有其中任意一项操作的用户才能看到它。" />}</FormModal>}
    {editing?.kind === 'action' && <FormModal<{ name: string; code: string }> title={action ? '修改操作名称' : `为“${editing.menu.name}”添加操作`} initial={{ name: action?.name, code: action?.code }} close={() => setEditing(undefined)}
      submit={async v => { await (action ? http('/admin/actions/' + action.id, 'PUT', { name: v.name }) : http(`/admin/menus/${editing.menu.id}/actions`, 'POST', v)); await changed(); }}>
      <Form.Item name="name" label="名称" rules={[{ required: true, whitespace: true, message: '请填写名称' }]}><Input maxLength={50} placeholder="例如：导出报表" /></Form.Item>
      <Form.Item name="code" label="权限码" extra="新操作会自动授予管理员。权限码要在后端接口中检查才会限制访问。" rules={[{ required: true, message: '请填写权限码' }, { pattern: /^[a-z][a-z0-9-]*(:[a-z0-9-]+)+$/, message: '格式如 report:export' }]}><Input disabled={!!action} maxLength={100} placeholder="report:export" /></Form.Item></FormModal>}
  </Card>;
}
