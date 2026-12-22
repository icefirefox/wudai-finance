// 角色管理：为角色勾选每个菜单下的操作。
import { api, can, html, navChanged, onClick, onSubmit, refreshUser, toast } from '../common/core.js';

export async function roles(el, params) {
  const [list, tree] = await Promise.all([api('/admin/roles'), api('/admin/menus')]);
  const manage = can('role:manage'), creating = manage && params.has('new'), edit = creating ? { code: '', name: '', description: '', actions: [] } : list.find(r => r.code === params.get('edit'));
  const locked = !manage || edit?.code === 'ADMIN';
  // 目录展开成其下的菜单，每行一个菜单
  const rows = tree.flatMap(m => m.path ? [{ ...m, group: '' }] : m.children.map(c => ({ ...c, group: m.name })));
  const total = rows.reduce((n, m) => n + m.actions.length, 0);
  el.innerHTML = html`<div class="row between"><h1>角色管理</h1>${manage ? html`<a class="btn primary" href="#/admin/roles?new=1">新建角色</a>` : ''}</div>
    ${edit ? html`<section class="card"><header><h2>${creating ? '新建角色' : edit.name}</h2></header><form class="stack" id="edit">
      <div class="row">${creating ? html`<label class="field">编码<input name="code" required pattern="[A-Z][A-Z0-9_]{1,49}" title="大写字母、数字或下划线，以字母开头" placeholder="例如 ANALYST"></label>` : ''}
        <label class="field">名称<input name="name" required maxlength="100" value="${edit.name}" ${manage ? '' : html`disabled`}></label><label class="field" style="flex:2 1 260px">说明<input name="description" maxlength="500" value="${edit.description || ''}" ${manage ? '' : html`disabled`}></label></div>
      ${edit.code === 'ADMIN' ? html`<p class="small muted">管理员始终拥有全部操作，不能修改。</p>` : ''}
      <div class="scroll"><table><thead><tr><th>菜单</th><th>可用操作</th></tr></thead><tbody>${rows.map(m => html`<tr><td class="nowrap"><label class="check"><input type="checkbox" data-menu="${m.id}" ${locked || !m.actions.length ? html`disabled` : ''}>${m.group ? html`<span class="muted">${m.group} /</span>` : ''}${m.name}</label></td>
        <td><div class="row">${m.actions.length ? m.actions.map(a => html`<label class="check" title="${a.code}"><input type="checkbox" name="action" value="${a.code}" data-of="${m.id}" ${edit.actions.includes(a.code) ? html`checked` : ''} ${locked || !can(a.code) ? html`disabled` : ''}>${a.name}</label>`) : html`<span class="small muted">还没有操作</span>`}</div></td></tr>`)}</tbody></table></div>
      <p class="error" role="alert"></p><div class="row">${manage ? html`<button class="btn primary">保存</button>` : ''}<a class="btn" href="#/admin/roles">${manage ? '取消' : '关闭'}</a></div></form></section>` : ''}
    <section class="card"><div class="scroll"><table><thead><tr><th>角色</th><th>编码</th><th class="hide-s">说明</th><th class="r">操作数</th><th></th></tr></thead><tbody>${list.map(r => html`<tr><td class="nowrap"><b>${r.name}</b>${r.builtin ? html` <span class="tag">内置</span>` : ''}</td><td class="small">${r.code}</td><td class="small hide-s">${r.description}</td><td class="r num">${r.actions.length} / ${total}</td>
      <td class="r nowrap"><a class="btn link" href="#/admin/roles?edit=${r.code}">${manage ? '授权' : '查看'}</a>${manage && !r.builtin ? html`<button class="btn link" data-del="${r.code}">删除</button>` : ''}</td></tr>`)}</tbody></table></div></section>`;
  onClick(el, '[data-del]', async b => { if (confirm('确定删除这个角色？')) { await api('/admin/roles/' + b.dataset.del, 'DELETE'); await roles(el, new URLSearchParams()); } });
  if (!edit) return;
  const form = el.querySelector('#edit');
  const sync = () => form.querySelectorAll('[data-menu]').forEach(m => {
    const all = [...form.querySelectorAll(`[data-of="${m.dataset.menu}"]`)], on = all.filter(x => x.checked).length;
    m.checked = on > 0 && on === all.length;
    m.indeterminate = on > 0 && on < all.length;
  });
  form.addEventListener('change', e => {
    if (e.target.dataset.menu) form.querySelectorAll(`[data-of="${e.target.dataset.menu}"]:not(:disabled)`).forEach(x => { x.checked = e.target.checked; });
    sync();
  });
  sync();
  onSubmit(form, async f => {
    const body = { name: f.name, description: f.description, actions: [...form.querySelectorAll('[name=action]:checked')].map(x => x.value) };
    if (creating) await api('/admin/roles', 'POST', { ...body, code: f.code }); else await api('/admin/roles/' + edit.code, 'PUT', body);
    await refreshUser();
    navChanged();
    toast('已保存');
    location.hash = '#/admin/roles';
  });
}
