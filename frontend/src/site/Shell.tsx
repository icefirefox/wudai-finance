import { useEffect, useRef } from 'react';
import { Link, Outlet, useLocation } from 'react-router';
import { useSession } from '../shared/session';
import { useUnread } from './message/unread';
import { safeUrl } from './ui';

function NavLink({ name, path }: { name: string; path: string }) {
  const { pathname } = useLocation(), unread = useUnread(s => s.count);
  if (!path.startsWith('/')) return <a className="nav" href={safeUrl(path)} target="_blank" rel="noopener noreferrer">{name}</a>;
  const n = path === '/messages' ? unread : 0;
  const current = path === pathname || (path === '/' && pathname.startsWith('/stock/'));
  return <Link className="nav" to={path} aria-current={current ? 'page' : undefined}>{name}{n > 0 && <span className="badge" aria-label={`${n} 条未读`}>{n > 99 ? '99+' : n}</span>}</Link>;
}

/** 左侧导航加内容区；手机上导航移到顶部。 */
export function Shell() {
  const me = useSession(s => s.me)!, demo = useSession(s => s.config!.demo), { pathname } = useLocation();
  const side = useRef<HTMLElement>(null);
  useEffect(() => { side.current?.querySelector('[aria-current]')?.scrollIntoView({ block: 'nearest', inline: 'center' }); }, [pathname]);
  return <div className="shell">
    <nav className="side" aria-label="主导航" ref={side}>
      <Link className="brand" to="/"><img src="/favicon.svg" alt="" /><span>无待金融</span></Link>
      {me.menus.filter(m => m.path).map(m => <NavLink key={m.id} name={m.name} path={m.path!} />)}
      <NavLink name="设置" path="/settings" />
      {me.adminMenus.length > 0 && <a className="nav" href="/admin/">管理后台</a>}
      {me.menus.filter(m => !m.path).flatMap(g => [<div key={g.id} className="group">{g.name}</div>, ...g.children.map(m => <NavLink key={m.id} name={m.name} path={m.path!} />)])}
    </nav>
    <main>
      {demo && <div className="demo">演示模式：证券、行情和资讯均为虚构，仅用于展示功能。</div>}
      <div className="stack" style={{ gap: 18 }}><Outlet /></div>
    </main>
  </div>;
}
