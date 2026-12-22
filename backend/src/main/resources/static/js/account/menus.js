// 菜单管理：维护菜单，以及每个菜单下的操作。
import { api, can, hasPage, html, navChanged, onClick, onSubmit, refreshUser, toast } from '../common/core.js';

export async function menus(el, params) {
  const tree = await api('/admin/menus'), manage = can('menu:manage'), rows = tree.flatMap(m => [m, ...m.children]);
  const pick = k => manage && rows.find(m => m.id === +params.get(k)), creating = manage && params.has('new');
  const edit = creating ? { name: '', path: '', parentId: null, sortOrder: 100, visible: true } : pick('edit'), owner = pick('actions');
  const kind = m => !m.path ? '目录' : /^https:/.test(m.path) ? '外部链接' : hasPage(m.path) ? '页面' : '页面未开发';
  const done = async () => { await refreshUser(); navChanged(); toast('已保存'); };
  el.innerHTML = html`<div class="row between"><h1>菜单管理</h1>${manage ? html`<a class="btn primary" href="#/admin/menus?new=1">新建菜单</a>` : ''}</div>
    ${edit ? html`<section class="card"><header><h2>${creating ? '新建菜单' : '修改 ' + edit.name}</h2></header><form class="stack" id="edit"><div class="row">
      <label class="field">名称<input name="name" required maxlength="50" value="${edit.name}"></label>
      <label class="field">上级目录<select name="parentId"><option value="">无（第一级）</option>${tree.filter(m => !m.path && m.id !== edit.id).map(m => html`<option value="${m.id}" ${m.id === edit.parentId ? html`selected` : ''}>${m.name}</option>`)}</select></label>
      <label class="field" style="flex:2 1 240px">地址（目录留空）<input name="path" maxlength="500" value="${edit.path || ''}" placeholder="/reports 或 https://…" ${edit.builtin ? html`readonly` : ''}></label>
      <label class="field" style="flex:0 1 100px">排序<input name="sortOrder" type="number" required value="${edit.sortOrder}"></label></div>
      <label class="check"><input type="checkbox" name="visible" ${edit.visible ? html`checked` : ''}>在导航中显示</label>
      ${creating ? html`<p class="small muted">创建后请为菜单添加操作，再到角色管理中授权。拥有其中任意一项操作的用户才能看到它。</p>` : ''}
      <p class="error" role="alert"></p><div class="row"><button class="btn primary">保存</button><a class="btn" href="#/admin/menus">取消</a></div></form></section>` : ''}
    ${owner ? html`<section class="card"><header><h2>${owner.name} 的操作</h2><a class="btn" href="#/admin/menus">关闭</a></header>
      ${owner.actions.length ? html`<div class="scroll"><table><thead><tr><th>名称</th><th>权限码</th><th></th></tr></thead><tbody>${owner.actions.map(a => html`<tr><td>${a.name}${a.builtin ? html` <span class="tag">内置</span>` : ''}</td><td class="small">${a.code}</td><td class="r nowrap"><button class="btn link" data-rename="${a.id}">改名</button>${a.builtin ? '' : html`<button class="btn link" data-del-action="${a.id}">删除</button>`}</td></tr>`)}</tbody></table></div>` : ''}
      <form class="row" id="add" style="margin-top:12px"><label class="field">名称<input name="name" required maxlength="50" placeholder="例如：导出报表"></label><label class="field">权限码<input name="code" required maxlength="100" pattern="[a-z][a-z0-9\\-]*(:[a-z0-9\\-]+)+" title="格式如 report:export" placeholder="report:export"></label><button class="btn primary" style="align-self:flex-end">添加操作</button><p class="error" role="alert" style="flex-basis:100%"></p></form>
      <p class="small muted">新操作会自动授予管理员。权限码要在后端接口中检查才会限制访问。</p></section>` : ''}
    <section class="card"><div class="scroll"><table><thead><tr><th>菜单</th><th>类型</th><th class="hide-s">地址</th><th>操作</th><th></th></tr></thead><tbody>${rows.map(m => html`<tr><td class="nowrap" style="${m.parentId ? 'padding-left:32px' : ''}">${m.name}${m.visible ? '' : html` <span class="tag">已隐藏</span>`}</td><td class="small nowrap">${kind(m)}</td><td class="small hide-s">${m.path}</td>
      <td class="small">${m.actions.map(a => a.name).join('、')}</td><td class="r nowrap">${manage ? html`${m.path ? html`<a class="btn link" href="#/admin/menus?actions=${m.id}">操作</a>` : ''}<a class="btn link" href="#/admin/menus?edit=${m.id}">修改</a>${m.builtin ? '' : html`<button class="btn link" data-del="${m.id}">删除</button>`}` : ''}</td></tr>`)}</tbody></table></div></section>`;
  const reload = () => menus(el, params);
  onClick(el, '[data-del]', async b => { if (confirm('确定删除这个菜单？')) { await api('/admin/menus/' + b.dataset.del, 'DELETE'); await done(); await reload(); } });
  onClick(el, '[data-del-action]', async b => { if (confirm('删除后会从所有角色中移除，确定删除？')) { await api('/admin/actions/' + b.dataset.delAction, 'DELETE'); await done(); await reload(); } });
  onClick(el, '[data-rename]', async b => {
    const name = prompt('新的名称', owner.actions.find(a => a.id === +b.dataset.rename).name);
    if (name?.trim()) { await api('/admin/actions/' + b.dataset.rename, 'PUT', { name }); await reload(); }
  });
  if (edit) onSubmit(el.querySelector('#edit'), async f => {
    const body = { name: f.name, path: f.path, parentId: f.parentId ? +f.parentId : null, sortOrder: +f.sortOrder, visible: !!f.visible };
    await api(creating ? '/admin/menus' : '/admin/menus/' + edit.id, creating ? 'POST' : 'PUT', body);
    await done();
    location.hash = '#/admin/menus';
  });
  if (owner) onSubmit(el.querySelector('#add'), async f => { await api(`/admin/menus/${owner.id}/actions`, 'POST', f); await done(); await reload(); });
}
