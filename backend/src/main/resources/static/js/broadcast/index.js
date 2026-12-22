// 群发模块。
import { api, dateOf, html, onClick, onSubmit, state, toast } from '../common/core.js';

function broadcast(el) {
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

export const adminRoutes = [{ path: 'admin/broadcast', title: '群发消息', view: broadcast, permission: 'broadcast:send' }];
