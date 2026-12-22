// 行情模块：市场概览和个股分析。
import { api, can, empty, fmt, html, onClick, onSeg, pressed, seg, signed, tone } from '../common/core.js';
import { articleItem } from '../news/articles.js';
import { disposeChart, drawStock, spark } from './charts.js';

const NONE = { items: [] };
const recent = (category, size) => can('news:read') ? api(`/articles?category=${category}&size=${size}`) : NONE;
async function market(el) {
  const [quotes, news, listing] = await Promise.all([api('/instruments'), recent('NEWS', 6), recent('LISTING', 5)]);
  let filter = quotes.some(q => q.watched) ? 'watch' : 'all';
  el.innerHTML = html`<h1>市场概览</h1><div class="cols">
    <section class="card"><header><h2>行情</h2>${seg('filter', [['watch', '自选'], ['all', '全部']], filter)}</header><div id="quotes" class="scroll"></div></section>
    <div class="stack"><section class="card"><header><h2>最新资讯</h2><a class="small" href="#/news">查看全部</a></header>${news.items.length ? news.items.map(articleItem) : empty('暂无资讯')}</section>
    <section class="card"><header><h2>上市动态</h2><a class="small" href="#/news?tab=LISTING">查看全部</a></header>${listing.items.length ? listing.items.map(articleItem) : empty('暂无上市动态')}</section></div></div>`;
  const draw = () => {
    const box = el.querySelector('#quotes'), list = quotes.filter(q => filter === 'all' || q.watched);
    box.innerHTML = !list.length ? empty(filter === 'all' ? '还没有证券，请管理员在后台添加' : '还没有自选，在“全部”中点星标添加') : html`<table><thead><tr><th></th><th>名称</th><th class="hide-s">近 30 日</th><th class="r">收盘</th><th class="r">涨跌幅</th><th class="r hide-s">日期</th></tr></thead><tbody>
      ${list.map(q => html`<tr class="go" data-id="${q.id}"><td><button class="star" data-id="${q.id}" aria-pressed="${pressed(q.watched)}" aria-label="自选 ${q.name}">${q.watched ? '★' : '☆'}</button></td>
        <td><a href="#/stock/${q.id}"><b>${q.name}</b></a><div class="small muted">${q.symbol}${q.demo ? ' · 模拟' : ''}</div></td><td class="hide-s">${spark(q.spark)}</td>
        <td class="r num">${fmt(q.close)}</td><td class="r num ${tone(q.changePct)}">${signed(q.changePct)}%</td><td class="r num small muted hide-s">${q.date}</td></tr>`)}</tbody></table>`;
    box.querySelectorAll('tr.go').forEach(r => r.addEventListener('click', () => location.hash = '#/stock/' + r.dataset.id));
    onClick(box, '.star', async b => {
      const q = quotes.find(x => x.id === +b.dataset.id);
      await api(`/instruments/${q.id}/watch`, q.watched ? 'DELETE' : 'PUT');
      q.watched = !q.watched;
      draw();
    });
  };
  onSeg(el, 'filter', v => { filter = v; draw(); });
  draw();
}

async function stock(el, params, id) {
  const [r, news] = await Promise.all([api(`/instruments/${id}/analysis`), can('news:read') ? api(`/instruments/${id}/articles`) : []]);
  const last = r.bars.at(-1), prev = r.bars.at(-2);
  if (!prev) { el.innerHTML = html`<h1>${r.name}</h1><div class="card">${empty('暂无行情数据')}</div>`; return; }
  const view = { overlay: 'ma', sub: 'macd', days: 120 }, change = last.close - prev.close, pct = (last.close / prev.close - 1) * 100;
  const patterns = r.patterns.toReversed().slice(0, 15);
  el.innerHTML = html`<div class="row between"><div><h1>${r.name} <span class="muted small">${r.symbol} ${r.exchange}</span></h1>
      <div class="row"><span class="price num ${tone(change)}">${fmt(last.close)}</span><span class="num ${tone(change)}">${signed(change)}　${signed(pct)}%</span><span class="muted small">${r.asOf} 收盘 ${r.currency}</span></div></div>
      <div class="row"><a class="btn" href="#/ask?instrument=${id}">就此提问</a><a class="btn primary" href="#/tasks?instrument=${id}">设置提醒</a></div></div>
    <section class="signals" aria-label="技术指标状态">${r.signals.map(s => html`<div><span class="small muted">${s.label}</span><b class="num">${s.tone === 'UP' ? '▲ ' : s.tone === 'DOWN' ? '▼ ' : ''}${s.value}</b><span class="small muted">${s.note}</span></div>`)}</section>
    <section class="card"><header><div class="row">${seg('days', [[60, '3 月'], [120, '6 月'], [250, '1 年'], [500, '2 年']], view.days)}${seg('overlay', [['ma', '均线'], ['boll', '布林带']], view.overlay)}${seg('sub', [['macd', 'MACD'], ['rsi', 'RSI'], ['kdj', 'KDJ']], view.sub)}</div><span class="small muted">三角标记为识别到的形态</span></header><div id="chart"></div></section>
    <div class="cols"><section class="card"><header><h2>形态识别</h2><span class="small muted">最近 ${patterns.length} 个</span></header>${patterns.length ? html`<div class="scroll"><table><thead><tr><th>确认日</th><th>形态</th><th>含义</th><th>说明</th></tr></thead><tbody>
      ${patterns.map(p => html`<tr><td class="num">${p.date}</td><td class="nowrap"><b>${p.name}</b></td><td class="num ${p.bias === 'BULLISH' ? 'up' : 'down'}">${p.bias === 'BULLISH' ? '▲ 偏多' : '▼ 偏空'}</td><td class="small">${p.detail}</td></tr>`)}</tbody></table></div>` : empty('近期没有识别到形态')}</section>
    <section class="card"><header><h2>相关资讯</h2></header>${news.length ? news.map(articleItem) : empty('暂无相关资讯')}</section></div>
    <p class="small muted">指标和形态根据历史价格按固定规则计算，不预示未来走势，不构成投资建议。</p>`;
  const draw = () => drawStock(el.querySelector('#chart'), r, view);
  for (const k of ['days', 'overlay', 'sub']) onSeg(el, k, v => { view[k] = k === 'days' ? +v : v; draw(); });
  draw();
  return disposeChart;
}

export const routes = [
  { path: '', view: market, permission: 'market:read' },
  { path: 'stock/:id', view: stock, permission: 'market:read', parent: '' },
];
