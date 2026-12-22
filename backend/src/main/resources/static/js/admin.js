// 运营后台页面。
import { api, can, dateOf, empty, expiryOf, html, onClick, onSubmit, refreshUser, state, toast, when } from './core.js';
import { onSeg, seg } from './pages.js';

export async function questions(el) {
  let status = 'OPEN';
  el.innerHTML = html`<div class="row between"><h1>用户提问</h1>${seg('status', [['OPEN', '待处理'], ['ANSWERED', '已回复']], status)}</div><div id="list" class="stack"></div>`;
  const load = async () => {
    const r = await api('/admin/questions?size=50&status=' + status), box = el.querySelector('#list');
    box.innerHTML = r.items.length ? html`${r.items.map(q => html`<section class="card stack" data-id="${q.id}"><div class="row small muted"><b>${q.userName}</b><span>${q.userEmail}</span><span class="tag ${q.plan === 'PRO' ? 'on' : ''}">${q.plan === 'PRO' ? '付费' : '免费'}</span><span>${when(q.createdAt)}</span>${q.instrument ? html`<span class="tag">${q.instrument}</span>` : ''}</div>
      <p class="pre"><b>${q.content}</b></p>${q.status === 'ANSWERED' ? html`<p class="pre">${q.answer}</p>` : html`<form class="stack"><label class="field">回复<textarea name="answer" required maxlength="20000" rows="9">${q.aiDraft || ''}</textarea></label><p class="error" role="alert"></p>
        <div class="row"><button type="button" class="btn" data-draft>${state.config.aiEnabled ? '用 AI 起草' : '汇总数据起草'}</button><button class="btn primary">发送回复</button><label class="check"><input type="checkbox" name="email" checked>同时发邮件</label></div></form>`}</section>`)}` : html`<section class="card">${empty(status === 'OPEN' ? '没有待处理的问题' : '还没有回复过问题')}</section>`;
    box.querySelectorAll('form').forEach(form => {
      const id = form.closest('[data-id]').dataset.id;
      onClick(form, '[data-draft]', async () => {
        if (form.answer.value.trim() && !confirm('用新草稿覆盖当前内容？')) return;
        toast('正在起草，可能需要一两分钟');
        form.answer.value = (await api(`/admin/questions/${id}/draft`, 'POST')).draft;
      });
      onSubmit(form, async f => { await api(`/admin/questions/${id}/answer`, 'POST', { answer: f.answer, email: !!f.email }); toast('已回复'); await load(); });
    });
  };
  onSeg(el, 'status', v => { status = v; load().catch(e => toast(e.message)); });
  await load();
}

export function broadcast(el) {
  el.innerHTML = html`<h1>群发消息</h1><section class="card"><form class="stack"><label class="field">标题<input name="title" required maxlength="200"></label><label class="field">正文<textarea name="body" required maxlength="20000" rows="16"></textarea></label>
    <div class="row"><label class="field" style="max-width:220px">接收人<select name="audience"><option value="all">所有用户</option><option value="pro">仅付费用户</option></select></label><label class="check"><input type="checkbox" name="email" checked>同时发邮件给已订阅简报的用户</label></div>
    <p class="error" role="alert"></p><div class="row"><button type="button" class="btn" id="draft">${state.config.aiEnabled ? '用 AI 生成市场简报' : '汇总最新资讯'}</button><button class="btn primary">发送</button></div></form></section>`;
  const form = el.querySelector('form');
  onClick(el, '#draft', async () => {
    if (form.body.value.trim() && !confirm('用新草稿覆盖当前内容？')) return;
    toast('正在生成，可能需要一两分钟');
    form.body.value = (await api('/admin/broadcasts/draft', 'POST')).draft;
    if (!form.title.value) form.title.value = '市场简报 ' + dateOf(new Date());
  });
  onSubmit(form, async f => {
    if (!confirm(`确定发送给${f.audience === 'pro' ? '付费用户' : '所有用户'}？发出后不能撤回。`)) return;
    const r = await api('/admin/broadcasts', 'POST', { title: f.title, body: f.body, proOnly: f.audience === 'pro', email: !!f.email });
    form.reset();
    toast(`已发送给 ${r.recipients} 人`);
  });
}

const CATEGORY = { NEWS: '新闻', LISTING: '上市动态', FILING: '公司公告' };
export async function content(el) {
  const [stocks, sources] = await Promise.all([api('/admin/instruments'), api('/admin/sources')]);
  el.innerHTML = html`<h1>内容来源</h1>
    <section class="card stack"><header><h2>证券</h2><button class="btn" id="sync">立即更新行情</button></header>
      <form class="row"><label class="field">代码<input name="symbol" required maxlength="24"></label><label class="field">交易所（可留空）<input name="exchange" maxlength="24"></label><label class="field">名称<input name="name" required maxlength="120"></label><label class="field">币种<input name="currency" maxlength="8"></label><button class="btn primary" style="align-self:end">添加</button><p class="error" role="alert"></p></form>
      ${stocks.length ? html`<div class="scroll"><table><thead><tr><th>代码</th><th>名称</th><th>数据来源</th><th>更新时间</th><th>状态</th></tr></thead><tbody>${stocks.map(s => html`<tr><td>${s.symbol} <span class="muted small">${s.exchange}</span></td><td>${s.name}</td><td>${s.provider}</td><td class="small num">${when(s.syncedAt)}</td><td class="small">${s.syncError ? html`<span class="error">${s.syncError}</span>` : '正常'}</td></tr>`)}</tbody></table></div>` : empty('还没有证券')}</section>
    <section class="card stack"><header><h2>资讯来源（RSS / Atom）</h2><button class="btn" id="collect">立即抓取</button></header>
      <form class="row"><label class="field">名称<input name="name" required maxlength="100"></label><label class="field" style="flex:2 1 260px">地址<input name="url" type="url" required placeholder="https://"></label><label class="field">分类<select name="category">${Object.entries(CATEGORY).map(([k, v]) => html`<option value="${k}">${v}</option>`)}</select></label><button class="btn primary" style="align-self:end">添加</button><p class="error" role="alert"></p></form>
      <div class="scroll"><table><thead><tr><th>名称</th><th>分类</th><th>上次成功</th><th>状态</th><th></th></tr></thead><tbody>${sources.map(s => html`<tr><td>${s.name}</td><td>${CATEGORY[s.category]}</td><td class="small num">${when(s.fetchedAt)}</td><td class="small">${!s.enabled ? '已停用' : s.lastError ? html`<span class="error">${s.lastError}</span>` : s.fetchedAt ? '正常' : '等待抓取'}</td><td class="r"><button class="btn link" data-toggle="${s.id}" data-to="${s.enabled ? '' : '1'}">${s.enabled ? '停用' : '启用'}</button></td></tr>`)}</tbody></table></div></section>`;
  const [stockForm, sourceForm] = el.querySelectorAll('form');
  onSubmit(stockForm, async f => { await api('/admin/instruments', 'POST', f); toast('已添加'); await content(el); });
  onSubmit(sourceForm, async f => { await api('/admin/sources', 'POST', f); toast('已添加'); await content(el); });
  onClick(el, '[data-toggle]', async b => { await api(`/admin/sources/${b.dataset.toggle}/enabled`, 'PUT', { enabled: !!b.dataset.to }); await content(el); });
  onClick(el, '#sync', async () => { await api('/admin/instruments/sync', 'POST'); toast('已开始更新，稍后刷新查看'); });
  onClick(el, '#collect', async () => { await api('/admin/sources/collect', 'POST'); toast('已开始抓取，稍后刷新查看'); });
}

const ROLES = { USER: '普通用户', EDITOR: '运营编辑', ADMIN: '管理员' };
export async function users(el, params) {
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
    if (edit.id === state.user.id) { await refreshUser(); dispatchEvent(new Event('userchange')); }
    toast('已保存');
    go(page);
  });
}
