// 账号模块：登录注册、个人设置和用户管理。
import { api, applyTheme, can, dateOf, expiryOf, html, navChanged, onClick, onSeg, onSubmit, prefs, refreshUser, seg, state, toast, token, zones } from '../common/core.js';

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

const ROLES = { USER: '普通用户', EDITOR: '运营编辑', ADMIN: '管理员' };
async function users(el, params) {
  const q = params.get('q') || '', page = +params.get('page') || 0;
  const [r, roles] = await Promise.all([api(`/admin/users?sort=id,desc&page=${page}&email=${encodeURIComponent(q)}`), can('role:read') ? api('/admin/roles') : []]);
  const go = p => location.hash = `#/admin/users?q=${encodeURIComponent(q)}&page=${p}`, manage = can('user:manage'), edit = manage && r.items.find(u => u.id === +params.get('edit'));
  el.innerHTML = html`<div class="row between"><h1>用户</h1><form class="row" id="search"><input name="q" value="${q}" placeholder="按邮箱搜索" aria-label="按邮箱搜索" style="width:220px"><button class="btn">搜索</button><span class="error"></span></form></div>
    ${edit ? html`<section class="card"><header><h2>${edit.displayName} <span class="muted small">${edit.email}</span></h2></header><form class="stack" id="edit"><div class="row"><label class="field">套餐<select name="plan"><option value="FREE">免费</option><option value="PRO" ${edit.plan === 'PRO' ? html`selected` : ''}>付费</option></select></label>
      <label class="field">到期日（留空为长期）<input type="date" name="expiresAt" value="${edit.planExpiresAt ? edit.planExpiresAt.slice(0, 10) : ''}"></label><label class="field">额外提醒数量<input type="number" name="extraTaskQuota" min="0" max="1000" value="${edit.extraTaskQuota}"></label></div>
      ${roles.length ? html`<div class="row"><span>角色</span>${roles.map(x => html`<label class="check"><input type="checkbox" name="role" value="${x.code}" ${edit.roles.includes(x.code) ? html`checked` : ''}>${x.name}</label>`)}</div>` : ''}
      <p class="error" role="alert"></p><div class="row"><button class="btn primary">保存</button><a class="btn" href="#/admin/users?q=${encodeURIComponent(q)}&page=${page}">取消</a></div></form></section>` : ''}
    <section class="card"><div class="scroll"><table><thead><tr><th>用户</th><th>角色</th><th>套餐</th><th class="r">提醒额度</th><th>注册</th><th></th></tr></thead><tbody>${r.items.map(u => html`<tr><td><b>${u.displayName}</b><div class="small muted">${u.email}${u.emailVerified ? '' : '（未验证）'}</div></td><td class="small">${u.roles.map(x => ROLES[x] || x).join('、')}</td>
      <td class="small">${u.plan === 'PRO' ? '付费' + (u.planExpiresAt ? '，至 ' + expiryOf(u.planExpiresAt) : '') : '免费'}</td><td class="r num">${u.taskQuota}</td><td class="small num">${dateOf(u.createdAt)}</td>
      <td class="r" style="white-space:nowrap">${manage ? html`<a class="btn link" href="#/admin/users?q=${encodeURIComponent(q)}&page=${page}&edit=${u.id}">调整</a>${u.id === state.user.id ? '' : html`<button class="btn link" data-user="${u.id}" data-to="${u.enabled ? '' : '1'}">${u.enabled ? '停用' : '恢复'}</button>`}` : ''}</td></tr>`)}</tbody></table></div>
      ${r.totalPages > 1 ? html`<div class="row" style="justify-content:center;margin-top:12px"><button class="btn" id="prev">上一页</button><span class="small">${page + 1} / ${r.totalPages}</span><button class="btn" id="next">下一页</button></div>` : ''}</section>`;
  onSubmit(el.querySelector('#search'), f => { location.hash = `#/admin/users?q=${encodeURIComponent(f.q)}`; });
  onClick(el, '#prev', () => page > 0 && go(page - 1));
  onClick(el, '#next', () => page + 1 < r.totalPages && go(page + 1));
  onClick(el, '[data-user]', async b => { if (b.dataset.to || confirm('停用后该用户会立即退出登录，确定停用？')) { await api(`/admin/users/${b.dataset.user}/enabled`, 'PUT', { enabled: !!b.dataset.to }); await users(el, params); } });
  if (edit) onSubmit(el.querySelector('#edit'), async (f, form) => {
    if (roles.length) await api(`/admin/users/${edit.id}/roles`, 'PUT', { roleCodes: [...form.querySelectorAll('[name=role]:checked')].map(x => x.value) });
    await api(`/admin/users/${edit.id}/plan`, 'PUT', { plan: f.plan, expiresAt: f.plan === 'PRO' && f.expiresAt ? f.expiresAt + 'T23:59:59Z' : null, extraTaskQuota: +f.extraTaskQuota || 0 });
    if (edit.id === state.user.id) { await refreshUser(); navChanged(); }
    toast('已保存');
    go(page);
  });
}

/** 不需要登录的页面。 */
export const publicPages = { login, register, verify, unsubscribe };
export const routes = [{ path: 'settings', title: '设置', view: settings }];
export const adminRoutes = [{ path: 'admin/users', title: '用户', view: users, permission: 'user:read' }];
