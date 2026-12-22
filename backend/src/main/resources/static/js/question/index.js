// 提问模块：用户提问和后台回复。
import { api, empty, html, onClick, onSeg, onSubmit, seg, state, toast, when } from '../common/core.js';
import { instrumentOptions } from '../market/instruments.js';

async function ask(el, params) {
  const [quotes, mine] = await Promise.all([api('/instruments'), api('/questions')]);
  el.innerHTML = html`<h1>提问</h1><section class="card"><form class="stack">
      <label class="field">你想了解什么？<textarea name="content" required maxlength="2000" placeholder="例如：最近的利率决议对银行股有什么影响？"></textarea></label>
      <div class="row"><label class="field" style="max-width:280px">相关证券<select name="instrumentId">${instrumentOptions(quotes, params.get('instrument'))}</select></label></div>
      <p class="error" role="alert"></p><div class="row"><button class="btn primary">提交问题</button><span class="small muted">我们整理好资料后会回复到你的消息里。</span></div></form></section>
    <section class="card"><header><h2>我的问题</h2></header>${mine.items.length ? mine.items.map(q => html`<div class="item"><div class="row between"><span class="small muted">${when(q.createdAt)}${q.instrument ? ' · ' + q.instrument : ''}</span><span class="tag ${q.answer ? 'on' : ''}">${q.answer ? '已回复' : '整理中'}</span></div>
      <p class="title pre">${q.content}</p>${q.answer ? html`<details><summary class="small">查看回复</summary><p class="pre">${q.answer}</p></details>` : ''}</div>`) : empty('还没有提过问题')}</section>`;
  onSubmit(el.querySelector('form'), async f => {
    await api('/questions', 'POST', { content: f.content, instrumentId: f.instrumentId ? +f.instrumentId : null });
    toast('已提交');
    await ask(el, new URLSearchParams());
  });
}

async function questions(el) {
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

export const routes = [{ path: 'ask', title: '提问', view: ask, permission: 'question:ask' }];
export const adminRoutes = [{ path: 'admin/questions', title: '用户提问', view: questions, permission: 'question:answer' }];
