// 用户管理：分配角色、调整套餐、停用。
import { api, can, dateOf, expiryOf, html, navChanged, onClick, onSubmit, refreshUser, state, toast } from '../common/core.js';

export async function users(el, params) {
  const q = params.get('q') || '', page = +params.get('page') || 0;
  const [r, roles] = await Promise.all([api(`/admin/users?sort=id,desc&page=${page}&email=${encodeURIComponent(q)}`), can('role:read') ? api('/admin/roles') : []]);
  const go = p => location.hash = `#/admin/users?q=${encodeURIComponent(q)}&page=${p}`, setRole = can('user:role') && roles.length > 0, setPlan = can('user:plan'), edit = (setRole || setPlan) && r.items.find(u => u.id === +params.get('edit'));
  el.innerHTML = html`<div class="row between"><h1>用户</h1><form class="row" id="search"><input name="q" value="${q}" placeholder="按邮箱搜索" aria-label="按邮箱搜索" style="width:220px"><button class="btn">搜索</button><span class="error"></span></form></div>
    ${edit ? html`<section class="card"><header><h2>${edit.displayName} <span class="muted small">${edit.email}</span></h2></header><form class="stack" id="edit">${setPlan ? html`<div class="row"><label class="field">套餐<select name="plan"><option value="FREE">免费</option><option value="PRO" ${edit.plan === 'PRO' ? html`selected` : ''}>付费</option></select></label>
      <label class="field">到期日（留空为长期）<input type="date" name="expiresAt" value="${edit.planExpiresAt ? edit.planExpiresAt.slice(0, 10) : ''}"></label><label class="field">额外提醒数量<input type="number" name="extraTaskQuota" min="0" max="1000" value="${edit.extraTaskQuota}"></label></div>` : ''}
      ${setRole ? html`<div class="row"><span>角色</span>${roles.map(x => html`<label class="check"><input type="checkbox" name="role" value="${x.code}" ${edit.roles.includes(x.code) ? html`checked` : ''}>${x.name}</label>`)}</div>` : ''}
      <p class="error" role="alert"></p><div class="row"><button class="btn primary">保存</button><a class="btn" href="#/admin/users?q=${encodeURIComponent(q)}&page=${page}">取消</a></div></form></section>` : ''}
    <section class="card"><div class="scroll"><table><thead><tr><th>用户</th><th>角色</th><th>套餐</th><th class="r">提醒额度</th><th>注册</th><th></th></tr></thead><tbody>${r.items.map(u => html`<tr><td><b>${u.displayName}</b><div class="small muted">${u.email}${u.emailVerified ? '' : '（未验证）'}</div></td><td class="small">${u.roles.map(x => roles.find(y => y.code === x)?.name || x).join('、')}</td>
      <td class="small">${u.plan === 'PRO' ? '付费' + (u.planExpiresAt ? '，至 ' + expiryOf(u.planExpiresAt) : '') : '免费'}</td><td class="r num">${u.taskQuota}</td><td class="small num">${dateOf(u.createdAt)}</td>
      <td class="r" style="white-space:nowrap">${setRole || setPlan ? html`<a class="btn link" href="#/admin/users?q=${encodeURIComponent(q)}&page=${page}&edit=${u.id}">调整</a>` : ''}${!can('user:status') || u.id === state.user.id ? '' : html`<button class="btn link" data-user="${u.id}" data-to="${u.enabled ? '' : '1'}">${u.enabled ? '停用' : '恢复'}</button>`}</td></tr>`)}</tbody></table></div>
      ${r.totalPages > 1 ? html`<div class="row" style="justify-content:center;margin-top:12px"><button class="btn" id="prev">上一页</button><span class="small">${page + 1} / ${r.totalPages}</span><button class="btn" id="next">下一页</button></div>` : ''}</section>`;
  onSubmit(el.querySelector('#search'), f => { location.hash = `#/admin/users?q=${encodeURIComponent(f.q)}`; });
  onClick(el, '#prev', () => page > 0 && go(page - 1));
  onClick(el, '#next', () => page + 1 < r.totalPages && go(page + 1));
  onClick(el, '[data-user]', async b => { if (b.dataset.to || confirm('停用后该用户会立即退出登录，确定停用？')) { await api(`/admin/users/${b.dataset.user}/enabled`, 'PUT', { enabled: !!b.dataset.to }); await users(el, params); } });
  if (edit) onSubmit(el.querySelector('#edit'), async (f, form) => {
    if (setRole) await api(`/admin/users/${edit.id}/roles`, 'PUT', { roleCodes: [...form.querySelectorAll('[name=role]:checked')].map(x => x.value) });
    if (setPlan) await api(`/admin/users/${edit.id}/plan`, 'PUT', { plan: f.plan, expiresAt: f.plan === 'PRO' && f.expiresAt ? f.expiresAt + 'T23:59:59Z' : null, extraTaskQuota: +f.extraTaskQuota || 0 });
    if (edit.id === state.user.id) { await refreshUser(); navChanged(); }
    toast('已保存');
    go(page);
  });
}
