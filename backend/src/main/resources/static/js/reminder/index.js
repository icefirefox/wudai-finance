// 定时提醒模块。
import { api, empty, html, onClick, onSubmit, refreshUser, state, toast, when, zones } from '../common/core.js';
import { instrumentOptions } from '../market/instruments.js';

const FREQ = { DAILY: '每天', WEEKDAYS: '周一至周五', WEEKLY: '每周', ONCE: '仅一次' }, DAYS = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日'];
async function tasks(el, params) {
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

export const routes = [{ path: 'tasks', title: '提醒', view: tasks, permission: 'task:use' }];
