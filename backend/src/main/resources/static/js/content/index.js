// 内容来源：在一个页面里管理证券和资讯来源。
import { api, empty, html, onClick, onSubmit, toast, when } from '../common/core.js';

const CATEGORY = { NEWS: '新闻', LISTING: '上市动态', FILING: '公司公告' };
async function content(el) {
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

export const adminRoutes = [{ path: 'admin/content', title: '内容来源', view: content, permission: 'content:manage' }];
