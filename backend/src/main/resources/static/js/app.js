// 入口：路由、导航和启动。
import { api, applyTheme, can, empty, html, navChanged, refreshUser, registerPages, safeUrl, state, token } from './common/core.js';
import * as account from './account/index.js';
import * as broadcast from './broadcast/index.js';
import * as content from './content/index.js';
import * as market from './market/index.js';
import * as message from './message/index.js';
import * as news from './news/index.js';
import * as question from './question/index.js';
import * as reminder from './reminder/index.js';

// 地址到页面的对应关系；导航显示什么由后台“菜单管理”决定
const ROUTES = [market, news, question, reminder, message, broadcast, content, account].flatMap(m => m.routes);
const app = document.getElementById('app');
let cleanup, seq = 0;

const allowed = r => !r.permission || can(r.permission);
const currentPath = () => location.hash.replace(/^#\/?/, '').split('?')[0];
/** 路径中的 :id 匹配数字。 */
function find(path) {
  for (const route of ROUTES) {
    const m = path.match(new RegExp('^' + route.path.replace(':id', '(\\d+)') + '$'));
    if (m) return { route, id: m[1] };
  }
  return {};
}
function nav(route) {
  const current = '/' + (route?.parent ?? route?.path);
  const link = m => {
    if (!m.path.startsWith('/')) return html`<a class="nav" href="${safeUrl(m.path)}" target="_blank" rel="noopener noreferrer">${m.name}</a>`;
    const n = ROUTES.find(r => '/' + r.path === m.path)?.badge?.() || 0;
    return html`<a class="nav" href="#${m.path}" ${m.path === current ? html`aria-current="page"` : ''}>${m.name}${n ? html`<span class="badge" aria-label="${n} 条未读">${n > 99 ? '99+' : n}</span>` : ''}</a>`;
  };
  const menus = state.user.menus;
  return html`<a class="brand" href="#/"><img src="/favicon.svg" alt=""><span>无待金融</span></a>${menus.filter(m => m.path).map(link)}${link({ name: '设置', path: '/settings' })}${menus.filter(m => !m.path).map(g => html`<div class="group">${g.name}</div>${g.children.map(link)}`)}`;
}

async function route() {
  const mine = ++seq, [path, query] = location.hash.replace(/^#\/?/, '').split('?'), params = new URLSearchParams(query);
  cleanup?.();
  cleanup = null;
  if (Object.hasOwn(account.publicPages, path)) { account.publicPages[path](app, params); return; }
  if (!state.user) { location.hash = '#/login'; return; }
  const { route: entry, id } = find(path);
  app.innerHTML = html`<div class="shell"><nav class="side" aria-label="主导航">${nav(entry)}</nav><main>${state.config.demo ? html`<div class="demo">演示模式：证券、行情和资讯均为虚构，仅用于展示功能。</div>` : ''}<div id="page" class="stack" style="gap:18px"></div></main></div>`;
  app.querySelector('[aria-current]')?.scrollIntoView({ block: 'nearest', inline: 'center' });
  const page = app.querySelector('#page');
  if (!entry || !allowed(entry)) { page.innerHTML = html`<section class="card">${empty(entry ? '没有权限查看此页面' : '页面不存在')}</section>`; return; }
  try {
    const dispose = await entry.view(page, params, id);
    if (mine === seq) cleanup = dispose; else dispose?.();
  } catch (e) {
    if (mine === seq) page.innerHTML = html`<section class="card">${empty(e.message)}</section>`;
  }
}

addEventListener('hashchange', () => { scrollTo(0, 0); route(); });
addEventListener('navchange', () => { const s = app.querySelector('.side'); if (s) s.innerHTML = nav(find(currentPath()).route); });
matchMedia('(prefers-color-scheme: dark)').addEventListener('change', applyTheme);
const refresh = async () => { await refreshUser(); await message.refreshUnread(); };
addEventListener('signin', () => message.refreshUnread().then(navChanged).catch(() => {}));
// 每分钟刷新未读数
setInterval(() => { if (state.user && !document.hidden) refresh().then(navChanged).catch(() => {}); }, 60000);

registerPages(path => !!find(path.slice(1)).route);
applyTheme();
try {
  state.config = await api('/config');
  if (token.get()) await refresh();
} catch { /* 令牌失效时按未登录处理 */ }
state.config ? route() : app.innerHTML = html`<div class="auth"><section class="card">${empty('无法连接服务器，请稍后刷新')}</section></div>`;
