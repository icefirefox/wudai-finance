// 站内消息模块。
import { api, can, empty, html, navChanged, onClick, toast, when } from '../common/core.js';

let unread = 0;
export const refreshUnread = async () => { unread = can('message:read') ? (await api('/messages/unread-count')).unread : 0; };

const KIND = { REMINDER: '提醒', ANSWER: '回复', BROADCAST: '简报' };
async function inbox(el) {
  let page = 0;
  el.innerHTML = html`<div class="row between"><h1>消息</h1><button class="btn" id="all">全部标为已读</button></div><section class="card"><div id="list"></div><div class="row" style="justify-content:center"><button class="btn" id="more" hidden>加载更多</button></div></section>`;
  const list = el.querySelector('#list'), more = el.querySelector('#more');
  const badge = async () => { await refreshUnread(); navChanged(); };
  const load = async () => {
    const r = await api('/messages?page=' + page);
    list.insertAdjacentHTML('beforeend', r.items.map(m => html`<details class="msg ${m.read ? '' : 'unread'}" data-id="${m.id}"><summary><i class="dot"></i><span class="tag">${KIND[m.kind]}</span><span class="title">${m.title}</span><span class="small muted num">${when(m.createdAt)}</span></summary><p class="pre" style="padding:12px 0 0 18px">${m.body}</p></details>`).join(''));
    if (!r.totalElements) list.innerHTML = empty('还没有消息');
    more.hidden = ++page >= r.totalPages;
    list.querySelectorAll('details:not([data-bound])').forEach(d => {
      d.dataset.bound = '1';
      d.addEventListener('toggle', async () => {
        if (!d.open || !d.classList.contains('unread')) return;
        d.classList.remove('unread');
        await api(`/messages/${d.dataset.id}/read`, 'POST').then(badge).catch(e => toast(e.message));
      });
    });
  };
  onClick(el, '#more', load);
  onClick(el, '#all', async () => { await api('/messages/read-all', 'POST'); list.querySelectorAll('.unread').forEach(d => d.classList.remove('unread')); await badge(); });
  await load();
}

export const routes = [{ path: 'messages', title: '消息', view: inbox, permission: 'message:read', badge: () => unread }];
