// 入口：路由、导航和启动。
import { api, applyTheme, can, empty, html, refreshUser, state, token } from './core.js';
import * as pages from './pages.js';
import * as admin from './admin.js';

const PUBLIC = { login: pages.login, register: pages.register, verify: pages.verify, unsubscribe: pages.unsubscribe };
const NAV = [['', '市场', pages.market, 'market:read'], ['news', '资讯', pages.news, 'market:read'], ['ask', '提问', pages.ask, 'question:ask'], ['tasks', '提醒', pages.tasks, 'task:use'], ['messages', '消息', pages.inbox, 'message:read'], ['settings', '设置', pages.settings, null]];
const ADMIN = [['admin/questions', '用户提问', admin.questions, 'question:answer'], ['admin/broadcast', '群发消息', admin.broadcast, 'broadcast:send'], ['admin/content', '内容来源', admin.content, 'content:manage'], ['admin/users', '用户', admin.users, 'user:read']];
const app = document.getElementById('app');
let cleanup, seq = 0;

const allowed = p => !p || can(p);
function nav(current) {
  const link = ([path, text]) => html`<a class="nav" href="#/${path}" ${path === current ? html`aria-current="page"` : ''}>${text}${path === 'messages' && state.user.unreadMessages ? html`<span class="badge" aria-label="${state.user.unreadMessages} 条未读">${state.user.unreadMessages > 99 ? '99+' : state.user.unreadMessages}</span>` : ''}</a>`;
  const extra = ADMIN.filter(x => allowed(x[3]));
  return html`<a class="brand" href="#/"><img src="/favicon.svg" alt=""><span>无待金融</span></a>${NAV.filter(x => allowed(x[3])).map(link)}${extra.length ? html`<div class="group">运营后台</div>${extra.map(link)}` : ''}`;
}

async function route() {
  const mine = ++seq, [path, query] = location.hash.replace(/^#\/?/, '').split('?'), params = new URLSearchParams(query);
  cleanup?.();
  cleanup = null;
  if (PUBLIC[path]) { PUBLIC[path](app, params); return; }
  if (!state.user) { location.hash = '#/login'; return; }
  const stock = path.match(/^stock\/(\d+)$/), entry = stock ? ['', '', pages.stock, 'market:read'] : [...NAV, ...ADMIN].find(x => x[0] === path);
  app.innerHTML = html`<div class="shell"><nav class="side" aria-label="主导航">${nav(entry?.[0])}</nav><main>${state.config.demo ? html`<div class="demo">演示模式：证券、行情和资讯均为虚构，仅用于展示功能。</div>` : ''}<div id="page" class="stack" style="gap:18px"></div></main></div>`;
  app.querySelector('[aria-current]')?.scrollIntoView({ block: 'nearest', inline: 'center' });
  const page = app.querySelector('#page');
  if (!entry || !allowed(entry[3])) { page.innerHTML = html`<section class="card">${empty(entry ? '没有权限查看此页面' : '页面不存在')}</section>`; return; }
  try {
    const dispose = await entry[2](page, params, stock?.[1]);
    if (mine === seq) cleanup = dispose; else dispose?.();
  } catch (e) {
    if (mine === seq) page.innerHTML = html`<section class="card">${empty(e.message)}</section>`;
  }
}

addEventListener('hashchange', () => { scrollTo(0, 0); route(); });
addEventListener('userchange', () => { const s = app.querySelector('.side'); if (s) s.innerHTML = nav(location.hash.replace(/^#\/?/, '').split('?')[0]); });
matchMedia('(prefers-color-scheme: dark)').addEventListener('change', applyTheme);
// 每分钟刷新未读数
setInterval(() => { if (state.user && !document.hidden) refreshUser().then(() => dispatchEvent(new Event('userchange'))).catch(() => {}); }, 60000);

applyTheme();
try {
  state.config = await api('/config');
  if (token.get()) await refreshUser();
} catch { /* 令牌失效时按未登录处理 */ }
state.config ? route() : app.innerHTML = html`<div class="auth"><section class="card">${empty('无法连接服务器，请稍后刷新')}</section></div>`;
