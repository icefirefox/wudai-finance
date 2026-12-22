// 账号模块：登录注册、个人设置，以及用户、角色、菜单管理。
import { api, applyTheme, expiryOf, html, onClick, onSeg, onSubmit, prefs, refreshUser, seg, state, toast, token, zones } from '../common/core.js';
import { menus } from './menus.js';
import { roles } from './roles.js';
import { users } from './users.js';

function login(el, params, register = false) {
  el.innerHTML = html`<div class="auth"><form class="card stack">
    <div class="row"><img src="/favicon.svg" width="30" height="30" alt=""><h1>无待金融</h1></div>
    <p class="muted">${register ? '创建账号，免费使用 ' + state.config.freeTasks + ' 个定时提醒。' : '登录后查看行情、资讯和你的提醒。'}</p>
    ${register ? html`<label class="field">昵称<input name="displayName" required maxlength="60" autocomplete="nickname"></label>` : ''}
    <label class="field">邮箱<input name="email" type="email" required autocomplete="email"></label>
    <label class="field">密码<input name="password" type="password" required minlength="${register ? 8 : 1}" maxlength="72" autocomplete="${register ? 'new-password' : 'current-password'}">${register ? html`<span class="muted small">至少 8 位</span>` : ''}</label>
    <p class="error" role="alert"></p>
    <button class="btn primary">${register ? '注册' : '登录'}</button>
    <p class="small">${register ? html`已有账号？<a href="#/login">登录</a>` : html`还没有账号？<a href="#/register">注册</a>`}</p>
  </form></div>`;
  onSubmit(el.querySelector('form'), async f => {
    if (register) await api('/auth/register', 'POST', { ...f, timeZone: Intl.DateTimeFormat().resolvedOptions().timeZone || 'Asia/Shanghai' });
    token.set((await api('/auth/login', 'POST', { email: f.email, password: f.password })).accessToken);
    await refreshUser();
    dispatchEvent(new Event('signin'));
    location.hash = '#/';
  });
}
const register = (el, p) => login(el, p, true);

/** 邮件中的验证、退订链接：需要点按钮确认，避免邮箱的链接预扫描误触发。 */
const emailAction = (path, title, button, done) => (el, params) => {
  el.innerHTML = html`<div class="auth"><form class="card stack"><h1>${title}</h1><p class="error" role="alert"></p><button class="btn primary">${button}</button><a href="#/">返回首页</a></form></div>`;
  onSubmit(el.querySelector('form'), async (f, form) => {
    await api(path, 'POST', { token: params.get('token') || '' });
    form.innerHTML = html`<h1>${done}</h1><a href="#/">返回首页</a>`;
    if (token.get()) await refreshUser();
  });
};
const verify = emailAction('/auth/verify', '验证邮箱', '确认验证', '邮箱已验证');
const unsubscribe = emailAction('/auth/unsubscribe', '退订简报邮件', '确认退订', '已退订，不会再收到简报邮件');

async function settings(el) {
  const u = await refreshUser();
  el.innerHTML = html`<h1>设置</h1><section class="card"><header><h2>账号</h2><button class="btn" id="logout">退出登录</button></header>
      <p>${u.email} <span class="tag ${u.emailVerified ? 'on' : ''}">${u.emailVerified ? '已验证' : '未验证'}</span> ${!u.emailVerified && state.config.mailEnabled ? html`<button class="btn link" id="resend">重新发送验证邮件</button>` : ''}</p>
      <p class="muted">${u.plan === 'PRO' ? '付费用户' + (u.planExpiresAt ? '，到期时间 ' + expiryOf(u.planExpiresAt) : '') : '免费用户'}，可用 ${u.taskQuota} 个定时提醒</p></section>
    <section class="card"><header><h2>个人资料</h2></header><form class="stack"><div class="row"><label class="field">昵称<input name="displayName" required maxlength="60" value="${u.displayName}"></label><label class="field">时区<select name="timeZone">${zones(u.timeZone)}</select></label></div>
      <label class="check"><input type="checkbox" name="digestOptIn" ${u.digestOptIn ? html`checked` : ''}>通过邮件接收市场简报</label><p class="error" role="alert"></p><div><button class="btn primary">保存</button></div></form></section>
    <section class="card"><header><h2>显示</h2></header><div class="stack"><div class="row"><span>涨跌颜色</span>${seg('updown', [['red', '红涨绿跌'], ['green', '绿涨红跌']], prefs.get('updown') || 'red')}</div><div class="row"><span>外观</span>${seg('theme', [['auto', '跟随系统'], ['light', '浅色'], ['dark', '深色']], prefs.get('theme') || 'auto')}</div></div></section>`;
  for (const k of ['updown', 'theme']) onSeg(el, k, v => { prefs.set(k, v); applyTheme(); });
  onClick(el, '#logout', () => { token.set(null); state.user = null; location.hash = '#/login'; });
  onClick(el, '#resend', async () => { await api('/auth/resend-verification', 'POST'); toast('验证邮件已发送'); });
  onSubmit(el.querySelector('form'), async f => { state.user = await api('/auth/me', 'PUT', { ...f, digestOptIn: !!f.digestOptIn }); toast('已保存'); });
}

/** 不需要登录的页面。 */
export const publicPages = { login, register, verify, unsubscribe };
export const routes = [
  { path: 'settings', view: settings },
  { path: 'admin/users', view: users, permission: 'user:read' },
  { path: 'admin/roles', view: roles, permission: 'role:read' },
  { path: 'admin/menus', view: menus, permission: 'menu:read' },
];
