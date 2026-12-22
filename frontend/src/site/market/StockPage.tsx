import { useMemo, useState } from 'react';
import { Link, useParams } from 'react-router';
import { EChart } from '../../shared/EChart';
import { fmt, signed } from '../../shared/format';
import { http } from '../../shared/http';
import { can } from '../../shared/session';
import { useLoad } from '../../shared/useLoad';
import { type Article, ArticleList } from '../news/ArticleList';
import { Empty, LoadError, Seg, tone } from '../ui';
import { stockOption, type StockView } from './stockOption';
import type { Analysis } from './types';

function Chart({ data }: { data: Analysis }) {
  const [view, setView] = useState<StockView>({ overlay: 'ma', sub: 'macd', days: 120 });
  const option = useMemo(() => stockOption(data, view), [data, view]);
  return <section className="card"><header><div className="row">
    <Seg options={[[60, '3 月'], [120, '6 月'], [250, '1 年'], [500, '2 年']]} value={view.days} onChange={days => setView({ ...view, days })} />
    <Seg options={[['ma', '均线'], ['boll', '布林带']]} value={view.overlay} onChange={overlay => setView({ ...view, overlay })} />
    <Seg options={[['macd', 'MACD'], ['rsi', 'RSI'], ['kdj', 'KDJ']]} value={view.sub} onChange={sub => setView({ ...view, sub })} />
  </div><span className="small muted">三角标记为识别到的形态</span></header><EChart id="chart" option={option} /></section>;
}

export function StockPage() {
  const id = useParams().id!;
  const { data, error } = useLoad(() => Promise.all([http<Analysis>(`/instruments/${encodeURIComponent(id)}/analysis`), can('news:read') ? http<Article[]>(`/instruments/${encodeURIComponent(id)}/articles`) : []]), [id]);
  if (error || !data) return <LoadError error={error} />;
  const [r, news] = data, last = r.bars.at(-1), prev = r.bars.at(-2);
  if (!last || !prev) return <><h1>{r.name}</h1><div className="card"><Empty>暂无行情数据</Empty></div></>;
  const change = last.close - prev.close, pct = (last.close / prev.close - 1) * 100, patterns = r.patterns.toReversed().slice(0, 15);
  return <>
    <div className="row between"><div><h1>{r.name} <span className="muted small">{r.symbol} {r.exchange}</span></h1>
      <div className="row"><span className={'price num ' + tone(change)}>{fmt(last.close)}</span><span className={'num ' + tone(change)}>{signed(change)}　{signed(pct)}%</span><span className="muted small">{r.asOf} 收盘 {r.currency}</span></div></div>
      <div className="row"><Link className="btn" to={'/ask?instrument=' + id}>就此提问</Link><Link className="btn primary" to={'/tasks?instrument=' + id}>设置提醒</Link></div></div>
    <section className="signals" aria-label="技术指标状态">{r.signals.map(s => <div key={s.label}><span className="small muted">{s.label}</span><b className="num">{s.tone === 'UP' ? '▲ ' : s.tone === 'DOWN' ? '▼ ' : ''}{s.value}</b><span className="small muted">{s.note}</span></div>)}</section>
    <Chart data={r} />
    <div className="cols"><section className="card"><header><h2>形态识别</h2><span className="small muted">最近 {patterns.length} 个</span></header>
      {patterns.length ? <div className="scroll"><table><thead><tr><th>确认日</th><th>形态</th><th>含义</th><th>说明</th></tr></thead><tbody>
        {patterns.map((p, i) => <tr key={i}><td className="num">{p.date}</td><td className="nowrap"><b>{p.name}</b></td><td className={'num ' + (p.bias === 'BULLISH' ? 'up' : 'down')}>{p.bias === 'BULLISH' ? '▲ 偏多' : '▼ 偏空'}</td><td className="small">{p.detail}</td></tr>)}</tbody></table></div> : <Empty>近期没有识别到形态</Empty>}</section>
      <section className="card"><header><h2>相关资讯</h2></header><ArticleList items={news} empty="暂无相关资讯" /></section></div>
    <p className="small muted">指标和形态根据历史价格按固定规则计算，不预示未来走势，不构成投资建议。</p></>;
}
