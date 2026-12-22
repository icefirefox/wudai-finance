import { DownOutlined, HomeOutlined, LogoutOutlined, MenuFoldOutlined, MenuUnfoldOutlined, MoonOutlined, SunOutlined } from '@ant-design/icons';
import { Avatar, Breadcrumb, Button, Drawer, Dropdown, Flex, Grid, Layout, Menu, Result, Spin, Tabs, Tag, theme } from 'antd';
import { Activity, Suspense, useEffect, useState } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router';
import { can, useSession } from '../../shared/session';
import type { MenuItem } from '../../shared/types';
import { MenuIcon } from '../icons';
import { isExternal, PAGES, toRoute } from '../pages';
import { useTheme } from '../theme';

const key = (m: MenuItem) => !m.path ? 'group-' + m.id : isExternal(m.path) ? m.path : toRoute(m.path);

function SideMenu({ current, onNavigate }: { current: string; onNavigate: (key: string) => void }) {
  const menus = useSession(s => s.me!.adminMenus);
  const item = (m: MenuItem) => ({ key: key(m), icon: <MenuIcon name={m.icon} />, label: m.name });
  return <Menu theme="dark" mode="inline" selectedKeys={[current]} defaultOpenKeys={menus.filter(m => !m.path).map(key)}
    items={menus.map(m => m.path ? item(m) : { ...item(m), children: m.children.map(item) })} onClick={e => onNavigate(e.key)} />;
}

export function AdminLayout() {
  const { me, config, logout } = useSession(), menus = me!.adminMenus, { pathname } = useLocation(), navigate = useNavigate();
  const { dark, toggle } = useTheme(), { token } = theme.useToken(), wide = Grid.useBreakpoint().lg !== false;
  const [collapsed, setCollapsed] = useState(false), [drawer, setDrawer] = useState(false), [tabs, setTabs] = useState<string[]>([]);

  const leaves = menus.flatMap(m => m.path ? [{ menu: m, group: undefined as string | undefined }] : m.children.map(c => ({ menu: c, group: m.name })));
  const names = new Map(leaves.map(l => [key(l.menu), l.menu.name])), active = leaves.find(l => key(l.menu) === pathname);
  const entry = Object.hasOwn(PAGES, pathname) ? PAGES[pathname] : undefined, allowed = !!entry && can(entry.permission);
  useEffect(() => { if (allowed) setTabs(t => t.includes(pathname) ? t : [...t, pathname]); }, [pathname, allowed]);

  const home = leaves.map(l => key(l.menu)).find(k => Object.hasOwn(PAGES, k));
  if (!menus.length) return <Result status="403" title="你的账号没有后台权限" extra={<Flex gap={8} justify="center"><Button type="primary" href="/">前往用户端</Button><Button onClick={logout}>退出登录</Button></Flex>} />;
  if (pathname === '/' && home) return <Navigate to={home} replace />;

  const go = (k: string) => { setDrawer(false); if (isExternal(k)) window.open(k, '_blank', 'noopener'); else navigate(k); };
  const close = (k: string) => {
    const i = tabs.indexOf(k), rest = tabs.filter(t => t !== k);
    setTabs(rest);
    if (k === pathname) navigate(rest[Math.min(i, rest.length - 1)]);
  };
  const brand = <div className="brand"><img src="/favicon.svg" alt="" />{(!collapsed || !wide) && <span>无待金融</span>}</div>;
  const opened = tabs.filter(t => can(PAGES[t].permission));
  return <Layout style={{ height: '100%' }}>
    {wide ? <Layout.Sider collapsible trigger={null} collapsed={collapsed} width={220} collapsedWidth={66} style={{ overflow: 'auto' }}>{brand}<SideMenu current={pathname} onNavigate={go} /></Layout.Sider>
      : <Drawer open={drawer} onClose={() => setDrawer(false)} placement="left" size={230} closable={false} styles={{ body: { padding: 0, background: '#001529' } }}>{brand}<SideMenu current={pathname} onNavigate={go} /></Drawer>}
    <Layout style={{ minWidth: 0 }}>
      <Layout.Header style={{ background: token.colorBgContainer, display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <Flex align="center" gap={8}>
          <Button type="text" icon={collapsed || !wide ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />} aria-label="展开或收起菜单" onClick={() => wide ? setCollapsed(!collapsed) : setDrawer(true)} />
          <Breadcrumb items={active ? [...(active.group ? [{ title: active.group }] : []), { title: active.menu.name }] : []} />
        </Flex>
        <Flex align="center" gap={8}>
          {config!.demo && wide && <Tag color="warning">演示数据</Tag>}
          <Button type="text" icon={dark ? <SunOutlined /> : <MoonOutlined />} aria-label={dark ? '切换到浅色' : '切换到深色'} onClick={toggle} />
          <Dropdown trigger={['click']} menu={{ items: [
            { key: 'email', label: me!.email, disabled: true }, { type: 'divider' },
            { key: 'site', icon: <HomeOutlined />, label: <a href="/">前往用户端</a> },
            { key: 'logout', icon: <LogoutOutlined />, label: '退出登录', onClick: logout },
          ] }}><Button type="text" style={{ padding: '0 8px' }}><Avatar size={26} style={{ background: token.colorPrimary }}>{me!.displayName.slice(0, 1)}</Avatar>{wide && me!.displayName}<DownOutlined style={{ fontSize: 10 }} /></Button></Dropdown>
        </Flex>
      </Layout.Header>
      <Tabs className="admin-tabs" type="editable-card" hideAdd size="small" activeKey={pathname} onChange={k => navigate(k)} onEdit={k => close(String(k))}
        items={opened.map(t => ({ key: t, label: names.get(t) ?? t, closable: opened.length > 1 }))} style={{ background: token.colorBgContainer, padding: '6px 16px 0', flex: 'none' }} />
      <Layout.Content style={{ overflow: 'auto', padding: 16 }}>
        {/* 切换标签时保留各页面的输入和筛选；重新显示时刷新数据 */}
        {opened.map(t => { const Page = PAGES[t].page; return <Activity key={t} mode={t === pathname ? 'visible' : 'hidden'}><Suspense fallback={<Spin style={{ display: 'block', margin: '80px auto' }} />}><Page /></Suspense></Activity>; })}
        {!allowed && <Result status={entry ? '403' : '404'} title={entry ? '没有权限查看此页面' : '页面不存在或尚未开发'} />}
      </Layout.Content>
    </Layout>
  </Layout>;
}
