import { type ReactNode, useEffect } from 'react';
import { Navigate, Route, Routes, useLocation } from 'react-router';
import { can, useSession } from '../shared/session';
import type { SitePage } from '../shared/sitePages';
import { Login, Unsubscribe, Verify } from './account/AuthPages';
import { SettingsPage } from './account/SettingsPage';
import { MarketPage } from './market/MarketPage';
import { StockPage } from './market/StockPage';
import { InboxPage } from './message/InboxPage';
import { useUnread } from './message/unread';
import { NewsPage } from './news/NewsPage';
import { AskPage } from './question/AskPage';
import { TasksPage } from './reminder/TasksPage';
import { Shell } from './Shell';
import { Empty, Toast } from './ui';

/** 菜单可指向的页面；是否显示、叫什么名字由后台“菜单管理”决定。 */
const PAGES: Record<SitePage, { page: ReactNode; permission?: string }> = {
  '/': { page: <MarketPage />, permission: 'market:read' },
  '/news': { page: <NewsPage />, permission: 'news:read' },
  '/ask': { page: <AskPage />, permission: 'question:ask' },
  '/tasks': { page: <TasksPage />, permission: 'task:use' },
  '/messages': { page: <InboxPage />, permission: 'message:read' },
  '/settings': { page: <SettingsPage /> },
};
const Message = ({ text }: { text: string }) => <section className="card"><Empty>{text}</Empty></section>;
const guard = (page: ReactNode, permission?: string) => !permission || can(permission) ? page : <Message text="没有权限查看此页面" />;

export function App() {
  const { me, config, ready, start } = useSession(), { pathname } = useLocation();
  useEffect(() => { void start(); }, [start]);
  useEffect(() => { scrollTo(0, 0); }, [pathname]);
  // 每分钟刷新账号状态和未读数
  useEffect(() => {
    if (!me) return;
    const refresh = () => useUnread.getState().refresh().catch(() => {});
    void refresh();
    const timer = setInterval(() => { if (!document.hidden) useSession.getState().refresh().then(refresh).catch(() => {}); }, 60000);
    return () => clearInterval(timer);
  }, [me?.id]);
  if (!ready) return null;
  if (!config) return <div className="auth"><Message text="无法连接服务器，请稍后刷新" /></div>;
  return <>
    <Routes>
      <Route path="/verify" element={<Verify />} />
      <Route path="/unsubscribe" element={<Unsubscribe />} />
      {me ? <Route element={<Shell />}>
        {Object.entries(PAGES).map(([path, p]) => <Route key={path} path={path} element={guard(p.page, p.permission)} />)}
        <Route path="/stock/:id" element={guard(<StockPage />, 'market:read')} />
        <Route path="/login" element={<Navigate to="/" replace />} />
        <Route path="/register" element={<Navigate to="/" replace />} />
        <Route path="*" element={<Message text="页面不存在" />} />
      </Route> : <>
        <Route path="/register" element={<Login key="register" register />} />
        <Route path="*" element={<Login key="login" />} />
      </>}
    </Routes>
    <Toast />
  </>;
}
