// 用户端页面。每个页面函数接收容器和路由参数，自行取数和绑定事件。
import { api, articleItem, can, empty, expiryOf, fmt, html, instrumentOptions, onClick, onSubmit, prefs, applyTheme, refreshUser, signed, state, toast, token, tone, when, zones } from './core.js';
import { disposeChart, drawStock, spark } from './charts.js';

const pressed = v => v ? 'true' : 'false';
export const seg = (name, options, value) => html`<div class="seg" data-seg="${name}">${options.map(([k, t]) => html`<button type="button" data-value="${k}" aria-pressed="${pressed(String(k) === String(value))}">${t}</button>`)}</div>`;
export const onSeg = (root, name, fn) => root.querySelectorAll(`[data-seg="${name}"] button`).forEach(b => b.addEventListener('click', () => {
  b.parentElement.querySelectorAll('button').forEach(x => x.setAttribute('aria-pressed', pressed(x === b)));
  fn(b.dataset.value);
}));

export function login(el, params, register = false) {
  el.innerHTML = html`<div class="auth"><form class="card stack">
    <div class="row"><img src="/favicon.svg" width="30" height="30" alt=""><h1>无待金融</h1></div>
    <p class="muted">${register ? '创建账号，免费使用 ' + state.config.freeTasks + ' 个定时提醒。' : '登录后查看行情、资讯和你的提醒。'}</p>
    ${register ? html`<label class="field">昵称<input name="displayName" required maxlength="60" autocomplete="nickname"></label>` : ''}
    <label class="field">邮箱<input name="email" type="email" required autocomplete="email"></label>
    <label class="field">密码<input name="password" type="password" required minlength="${register ? 8 : 1}" maxlength="72" autocomplete="${register ? 'new-password' : 'current-password'}">${register ? html`<span class="muted small">至少 8 位</span>` : ''}</label>
    <p class="error" role="alert"></p>
    <button class="btn primary">${register ? '注册' : '登录'}</button>
    <p class="small">${register ? html`已有账号？<a href="#/login">登录</a>` : html`还没有账号？<a href="#/register">注册</a>`}</p>
  </form></div>`;
  onSubmit(el.querySelector('form'), async f => {
    if (register) await api('/auth/register', 'POST', { ...f, timeZone: Intl.DateTimeFormat().resolvedOptions().timeZone || 'Asia/Shanghai' });
    token.set((await api('/auth/login', 'POST', { email: f.email, password: f.password })).accessToken);
    await refreshUser();
    location.hash = '#/';
  });
}
export const register = (el, p) => login(el, p, true);

/** 邮件中的验证、退订链接：需要点按钮确认，避免邮箱的链接预扫描误触发。 */
const emailAction = (path, title, button, done) => (el, params) => {
  el.innerHTML = html`<div class="auth"><form class="card stack"><h1>${title}</h1><p class="error" role="alert"></p><button class="btn primary">${button}</button><a href="#/">返回首页</a></form></div>`;
  onSubmit(el.querySelector('form'), async (f, form) => {
    await api(path, 'POST', { token: params.get('token') || '' });
    form.innerHTML = html`<h1>${done}</h1><a href="#/">返回首页</a>`;
    if (token.get()) await refreshUser();
  });
};
export const verify = emailAction('/auth/verify', '验证邮箱', '确认验证', '邮箱已验证');
export const unsubscribe = emailAction('/auth/unsubscribe', '退订简报邮件', '确认退订', '已退订，不会再收到简报邮件');

export async function market(el) {
  const [quotes, news, listing] = await Promise.all([api('/instruments'), api('/articles?category=NEWS&size=6'), api('/articles?category=LISTING&size=5')]);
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

export async function stock(el, params, id) {
  const [r, news] = await Promise.all([api(`/instruments/${id}/analysis`), api(`/instruments/${id}/articles`)]);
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

export async function news(el, params) {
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

export async function ask(el, params) {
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

const FREQ = { DAILY: '每天', WEEKDAYS: '周一至周五', WEEKLY: '每周', ONCE: '仅一次' }, DAYS = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日'];
export async function tasks(el, params) {
  const [quotes, list] = await Promise.all([api('/instruments'), api('/tasks'), refreshUser()]);
  const u = state.user, full = list.length >= u.taskQuota, names = new Map(quotes.map(q => [q.id, q.name]));
  const editing = list.find(t => t.id === +params.get('edit'));
  const t = editing || { title: '', question: '', instrumentId: params.get('instrument'), frequency: 'DAILY', runTime: '09:00', dayOfWeek: 1, runDate: '', timeZone: u.timeZone, viaEmail: false, viaInbox: true };
  const opt = (v, text, cur) => html`<option value="${v}" ${String(v) === String(cur) ? html`selected` : ''}>${text}</option>`;
  el.innerHTML = html`<div class="row between"><h1>定时提醒</h1><div style="width:240px" class="stack"><span class="small">已用 ${list.length} / ${u.taskQuota} 个${u.plan === 'FREE' ? `，付费后可增至 ${state.config.proTasks} 个` : ''}</span><div class="meter"><i style="width:${Math.min(100, list.length / u.taskQuota * 100)}%"></i></div></div></div>
    <section class="card"><header><h2>${editing ? '修改提醒' : '新建提醒'}</h2></header>${full && !editing ? html`<p>已达到 ${u.taskQuota} 个的上限。删除不需要的提醒${u.plan === 'FREE' ? '，或联系我们升级付费' : ''}后可以继续添加。</p>` : html`<form class="stack">
      <div class="row"><label class="field">标题<input name="title" required maxlength="100" value="${t.title}" placeholder="例如：每日收盘回顾"></label><label class="field">相关证券<select name="instrumentId">${instrumentOptions(quotes, t.instrumentId)}</select></label></div>
      <label class="field">你关心的问题<textarea name="question" required maxlength="1000" placeholder="例如：最近走势如何，有没有重要消息？">${t.question}</textarea></label>
      <div class="row"><label class="field">频率<select name="frequency">${Object.entries(FREQ).map(([k, v]) => opt(k, v, t.frequency))}</select></label>
        <label class="field" data-for="WEEKLY">星期<select name="dayOfWeek">${DAYS.slice(1).map((d, i) => opt(i + 1, d, t.dayOfWeek))}</select></label>
        <label class="field" data-for="ONCE">日期<input type="date" name="runDate" value="${t.runDate || ''}"></label>
        <label class="field">时间<input type="time" name="runTime" required value="${t.runTime.slice(0, 5)}"></label><label class="field">时区<select name="timeZone">${zones(t.timeZone)}</select></label></div>
      <div class="row"><label class="check"><input type="checkbox" name="viaInbox" ${t.viaInbox ? html`checked` : ''}>站内消息</label><label class="check"><input type="checkbox" name="viaEmail" ${t.viaEmail ? html`checked` : ''}>邮件（${u.email}）</label>
        ${!state.config.mailEnabled ? html`<span class="small muted">系统还没有配置邮件服务，暂时只会发到站内</span>` : !u.emailVerified ? html`<span class="small muted">邮箱未验证，暂时只会发到站内，<a href="#/settings">去验证</a></span>` : ''}</div>
      <p class="error" role="alert"></p><div class="row"><button class="btn primary">${editing ? '保存' : '创建提醒'}</button>${editing ? html`<a class="btn" href="#/tasks">取消</a>` : ''}</div></form>`}</section>
    <section class="card"><header><h2>我的提醒</h2></header>${list.length ? html`<div class="scroll"><table><thead><tr><th>标题</th><th>时间</th><th class="hide-s">接收方式</th><th>下次执行</th><th></th></tr></thead><tbody>${list.map(x => html`<tr>
      <td><b>${x.title}</b><div class="small muted">${x.instrumentId ? names.get(x.instrumentId) + ' · ' : ''}${x.question.length > 40 ? x.question.slice(0, 40) + '…' : x.question}</div></td>
      <td class="small">${FREQ[x.frequency]}${x.frequency === 'WEEKLY' ? DAYS[x.dayOfWeek].slice(1) : ''}${x.runDate ? ' ' + x.runDate : ''} ${x.runTime.slice(0, 5)}<div class="muted">${x.timeZone}</div></td>
      <td class="small hide-s">${[x.viaInbox && '站内', x.viaEmail && '邮件'].filter(Boolean).join('、')}</td><td class="small num">${x.enabled ? when(x.nextRunAt) : '已暂停'}</td>
      <td class="r" style="white-space:nowrap"><button class="btn link" data-toggle="${x.id}">${x.enabled ? '暂停' : '启用'}</button><a class="btn link" href="#/tasks?edit=${x.id}">修改</a><button class="btn link" data-del="${x.id}">删除</button></td></tr>`)}</tbody></table></div>` : empty('还没有提醒')}</section>`;
  const reload = () => tasks(el, new URLSearchParams());
  onClick(el, '[data-toggle]', async b => { await api(`/tasks/${b.dataset.toggle}/enabled`, 'PUT', { enabled: !list.find(x => x.id === +b.dataset.toggle).enabled }); await reload(); });
  onClick(el, '[data-del]', async b => { if (confirm('确定删除这个提醒？')) { await api('/tasks/' + b.dataset.del, 'DELETE'); await reload(); } });
  const form = el.querySelector('form');
  if (!form) return;
  const sync = () => form.querySelectorAll('[data-for]').forEach(x => { x.hidden = x.dataset.for !== form.frequency.value; x.style.display = x.hidden ? 'none' : ''; });
  form.frequency.addEventListener('change', sync);
  sync();
  onSubmit(form, async f => {
    await api(editing ? '/tasks/' + editing.id : '/tasks', editing ? 'PUT' : 'POST', { ...f, instrumentId: f.instrumentId ? +f.instrumentId : null, dayOfWeek: +f.dayOfWeek, runDate: f.runDate || null, viaInbox: !!f.viaInbox, viaEmail: !!f.viaEmail });
    toast(editing ? '已保存' : '已创建');
    if (editing) location.hash = '#/tasks'; else await reload();
  });
}

const KIND = { REMINDER: '提醒', ANSWER: '回复', BROADCAST: '简报' };
export async function inbox(el) {
  let page = 0;
  el.innerHTML = html`<div class="row between"><h1>消息</h1><button class="btn" id="all">全部标为已读</button></div><section class="card"><div id="list"></div><div class="row" style="justify-content:center"><button class="btn" id="more" hidden>加载更多</button></div></section>`;
  const list = el.querySelector('#list'), more = el.querySelector('#more');
  const badge = async () => { await refreshUser(); dispatchEvent(new Event('userchange')); };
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

export async function settings(el) {
  const u = await refreshUser();
  el.innerHTML = html`<h1>设置</h1><section class="card"><header><h2>账号</h2><button class="btn" id="logout">退出登录</button></header>
      <p>${u.email} <span class="tag ${u.emailVerified ? 'on' : ''}">${u.emailVerified ? '已验证' : '未验证'}</span> ${!u.emailVerified && state.config.mailEnabled ? html`<button class="btn link" id="resend">重新发送验证邮件</button>` : ''}</p>
      <p class="muted">${u.plan === 'PRO' ? '付费用户' + (u.planExpiresAt ? '，到期时间 ' + expiryOf(u.planExpiresAt) : '') : '免费用户'}，可用 ${u.taskQuota} 个定时提醒</p></section>
    <section class="card"><header><h2>个人资料</h2></header><form class="stack"><div class="row"><label class="field">昵称<input name="displayName" required maxlength="60" value="${u.displayName}"></label><label class="field">时区<select name="timeZone">${zones(u.timeZone)}</select></label></div>
      <label class="check"><input type="checkbox" name="digestOptIn" ${u.digestOptIn ? html`checked` : ''}>通过邮件接收市场简报</label><p class="error" role="alert"></p><div><button class="btn primary">保存</button></div></form></section>
    <section class="card"><header><h2>显示</h2></header><div class="stack"><div class="row"><span>涨跌颜色</span>${seg('updown', [['red', '红涨绿跌'], ['green', '绿涨红跌']], prefs.get('updown') || 'red')}</div><div class="row"><span>外观</span>${seg('theme', [['auto', '跟随系统'], ['light', '浅色'], ['dark', '深色']], prefs.get('theme') || 'auto')}</div></div></section>`;
  for (const k of ['updown', 'theme']) onSeg(el, k, v => { prefs.set(k, v); applyTheme(); });
  onClick(el, '#logout', () => { token.set(null); state.user = null; location.hash = '#/login'; });
  onClick(el, '#resend', async () => { await api('/auth/resend-verification', 'POST'); toast('验证邮件已发送'); });
  onSubmit(el.querySelector('form'), async f => { state.user = await api('/auth/me', 'PUT', { ...f, digestOptIn: !!f.digestOptIn }); toast('已保存'); });
}
