import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router';
import { when } from '../../shared/format';
import { http } from '../../shared/http';
import { useSession } from '../../shared/session';
import { useLoad } from '../../shared/useLoad';
import { InstrumentOptions } from '../market/InstrumentOptions';
import type { Quote } from '../market/types';
import { ActionButton, Empty, Form, LoadError, toast, ZoneOptions } from '../ui';

const FREQ = { DAILY: '每天', WEEKDAYS: '周一至周五', WEEKLY: '每周', ONCE: '仅一次' }, DAYS = ['周一', '周二', '周三', '周四', '周五', '周六', '周日'];
interface TaskForm { title: string; question: string; instrumentId: number | null; frequency: keyof typeof FREQ; runTime: string; dayOfWeek: number; runDate: string | null; timeZone: string; viaEmail: boolean; viaInbox: boolean }
interface Task extends TaskForm { id: number; enabled: boolean; nextRunAt: string | null }

function Editor({ initial, id, quotes, saved }: { initial: TaskForm; id?: number; quotes: Quote[]; saved: () => Promise<void> }) {
  const [frequency, setFrequency] = useState(initial.frequency), { me, config } = useSession();
  return <Form submit={async f => {
    await http(id ? '/tasks/' + id : '/tasks', id ? 'PUT' : 'POST', { ...f, instrumentId: f.instrumentId ? +f.instrumentId : null, dayOfWeek: +(f.dayOfWeek ?? initial.dayOfWeek), runDate: f.runDate || null, viaInbox: !!f.viaInbox, viaEmail: !!f.viaEmail });
    toast(id ? '已保存' : '已创建');
    await saved();
  }} actions={<><button className="btn primary">{id ? '保存' : '创建提醒'}</button>{id && <Link className="btn" to="/tasks">取消</Link>}</>}>
    <div className="row"><label className="field">标题<input name="title" required maxLength={100} defaultValue={initial.title} placeholder="例如：每日收盘回顾" /></label>
      <label className="field">相关证券<select name="instrumentId" defaultValue={initial.instrumentId ?? ''}><InstrumentOptions list={quotes} /></select></label></div>
    <label className="field">你关心的问题<textarea name="question" required maxLength={1000} defaultValue={initial.question} placeholder="例如：最近走势如何，有没有重要消息？" /></label>
    <div className="row"><label className="field">频率<select name="frequency" value={frequency} onChange={e => setFrequency(e.target.value as keyof typeof FREQ)}>{Object.entries(FREQ).map(([k, v]) => <option key={k} value={k}>{v}</option>)}</select></label>
      {frequency === 'WEEKLY' && <label className="field">星期<select name="dayOfWeek" defaultValue={initial.dayOfWeek}>{DAYS.map((d, i) => <option key={d} value={i + 1}>{d}</option>)}</select></label>}
      {frequency === 'ONCE' && <label className="field">日期<input type="date" name="runDate" required defaultValue={initial.runDate ?? ''} /></label>}
      <label className="field">时间<input type="time" name="runTime" required defaultValue={initial.runTime.slice(0, 5)} /></label>
      <label className="field">时区<select name="timeZone" defaultValue={initial.timeZone}><ZoneOptions selected={initial.timeZone} /></select></label></div>
    <div className="row"><label className="check"><input type="checkbox" name="viaInbox" defaultChecked={initial.viaInbox} />站内消息</label><label className="check"><input type="checkbox" name="viaEmail" defaultChecked={initial.viaEmail} />邮件（{me!.email}）</label>
      {!config!.mailEnabled ? <span className="small muted">系统还没有配置邮件服务，暂时只会发到站内</span> : !me!.emailVerified && <span className="small muted">邮箱未验证，暂时只会发到站内，<Link to="/settings">去验证</Link></span>}</div>
  </Form>;
}

export function TasksPage() {
  const [params] = useSearchParams(), navigate = useNavigate(), [round, setRound] = useState(0), { me, config, refresh } = useSession(), u = me!;
  const { data, error, reload } = useLoad(async () => { const [quotes, list] = await Promise.all([http<Quote[]>('/instruments'), http<Task[]>('/tasks'), refresh()]); return { quotes, list }; }, []);
  if (!data) return <LoadError error={error} />;
  const { quotes, list } = data, names = new Map(quotes.map(q => [q.id, q.name])), full = list.length >= u.taskQuota;
  const editing = list.find(t => t.id === Number(params.get('edit')));
  const initial: TaskForm = editing ?? { title: '', question: '', instrumentId: Number(params.get('instrument')) || null, frequency: 'DAILY', runTime: '09:00', dayOfWeek: 1, runDate: null, timeZone: u.timeZone, viaEmail: false, viaInbox: true };
  const saved = async () => { setRound(r => r + 1); navigate('/tasks', { replace: true }); await reload(); };
  return <>
    <div className="row between"><h1>定时提醒</h1><div style={{ width: 240 }} className="stack"><span className="small">已用 {list.length} / {u.taskQuota} 个{u.plan === 'FREE' && `，付费后可增至 ${config!.proTasks} 个`}</span><div className="meter"><i style={{ width: Math.min(100, list.length / u.taskQuota * 100) + '%' }} /></div></div></div>
    <section className="card"><header><h2>{editing ? '修改提醒' : '新建提醒'}</h2></header>
      {full && !editing ? <p>已达到 {u.taskQuota} 个的上限。删除不需要的提醒{u.plan === 'FREE' && '，或联系我们升级付费'}后可以继续添加。</p>
        : <Editor key={`${editing?.id ?? 'new'}-${round}`} initial={initial} id={editing?.id} quotes={quotes} saved={saved} />}</section>
    <section className="card"><header><h2>我的提醒</h2></header>{list.length ? <div className="scroll"><table><thead><tr><th>标题</th><th>时间</th><th className="hide-s">接收方式</th><th>下次执行</th><th></th></tr></thead><tbody>{list.map(x => <tr key={x.id}>
      <td><b>{x.title}</b><div className="small muted">{x.instrumentId && names.get(x.instrumentId) + ' · '}{x.question.length > 40 ? x.question.slice(0, 40) + '…' : x.question}</div></td>
      <td className="small">{FREQ[x.frequency]}{x.frequency === 'WEEKLY' && DAYS[x.dayOfWeek - 1].slice(1)}{x.runDate && ' ' + x.runDate} {x.runTime.slice(0, 5)}<div className="muted">{x.timeZone}</div></td>
      <td className="small hide-s">{[x.viaInbox && '站内', x.viaEmail && '邮件'].filter(Boolean).join('、')}</td><td className="small num">{x.enabled ? when(x.nextRunAt) : '已暂停'}</td>
      <td className="r nowrap"><ActionButton className="btn link" action={async () => { await http(`/tasks/${x.id}/enabled`, 'PUT', { enabled: !x.enabled }); await reload(); }}>{x.enabled ? '暂停' : '启用'}</ActionButton><Link className="btn link" to={'/tasks?edit=' + x.id}>修改</Link>
        <ActionButton className="btn link" action={async () => { if (confirm('确定删除这个提醒？')) { await http('/tasks/' + x.id, 'DELETE'); await reload(); } }}>删除</ActionButton></td></tr>)}</tbody></table></div> : <Empty>还没有提醒</Empty>}</section></>;
}
