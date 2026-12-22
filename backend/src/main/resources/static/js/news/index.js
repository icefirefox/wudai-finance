// 资讯模块。
import { api, empty, html, onClick, onSeg, onSubmit, seg, toast } from '../common/core.js';
import { articleItem } from './articles.js';

async function news(el, params) {
  let tab = ['NEWS', 'LISTING', 'FILING'].includes(params.get('tab')) ? params.get('tab') : 'NEWS', q = '', page = 0, seq = 0;
  el.innerHTML = html`<h1>资讯</h1><div class="row between">${seg('tab', [['NEWS', '新闻'], ['LISTING', '上市动态'], ['FILING', '公司公告']], tab)}<form class="row" role="search"><input name="q" placeholder="搜索标题或摘要" aria-label="搜索资讯" maxlength="60" style="width:220px"><button class="btn">搜索</button><span class="error"></span></form></div>
    <section class="card"><div id="list"></div><div class="row" style="justify-content:center"><button class="btn" id="more" hidden>加载更多</button></div></section>`;
  const list = el.querySelector('#list'), more = el.querySelector('#more');
  const load = async reset => {
    if (reset) page = 0;
    const mine = ++seq, r = await api(`/articles?category=${tab}&q=${encodeURIComponent(q)}&page=${page}`);
    if (mine !== seq) return;
    if (reset) list.innerHTML = '';
    list.insertAdjacentHTML('beforeend', r.items.length ? r.items.map(articleItem).join('') : empty(q ? '没有匹配的资讯' : '暂无内容'));
    more.hidden = ++page >= r.totalPages;
  };
  onSeg(el, 'tab', v => { tab = v; load(true).catch(e => toast(e.message)); });
  onSubmit(el.querySelector('form'), f => { q = f.q; return load(true); });
  onClick(el, '#more', () => load(false));
  await load(true);
}

export const routes = [{ path: 'news', title: '资讯', view: news, permission: 'market:read' }];
