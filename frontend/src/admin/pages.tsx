import { type ComponentType, lazy } from 'react';

/** 后台已开发的页面。标题、图标和是否显示由“菜单管理”决定，这里只登记地址、组件和所需权限。 */
export const PAGES: Record<string, { page: ComponentType; permission: string }> = {
  '/dashboard': { page: lazy(() => import('./pages/DashboardPage')), permission: 'dashboard:view' },
  '/questions': { page: lazy(() => import('./pages/QuestionPage')), permission: 'question:answer' },
  '/broadcast': { page: lazy(() => import('./pages/BroadcastPage')), permission: 'broadcast:send' },
  '/instruments': { page: lazy(() => import('./pages/InstrumentPage')), permission: 'instrument:manage' },
  '/sources': { page: lazy(() => import('./pages/SourcePage')), permission: 'source:manage' },
  '/users': { page: lazy(() => import('./pages/UserPage')), permission: 'user:read' },
  '/roles': { page: lazy(() => import('./pages/RolePage')), permission: 'role:read' },
  '/menus': { page: lazy(() => import('./pages/MenuPage')), permission: 'menu:read' },
};

/** 菜单里的后台地址带 /admin 前缀，路由内不带。 */
export const toRoute = (menuPath: string) => menuPath.replace(/^\/admin(?=\/)/, '');
export const isExternal = (menuPath: string) => /^https:/.test(menuPath);
