import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { fmt, signed } from '../../shared/format';
import { http } from '../../shared/http';
import { can } from '../../shared/session';
import type { Page } from '../../shared/types';
import { useLoad } from '../../shared/useLoad';
import { type Article, ArticleList } from '../news/ArticleList';
import { ActionButton, Empty, LoadError, Seg, tone } from '../ui';
import { Spark } from './Spark';
import type { Quote } from './types';

const recent = async (category: string, size: number) => can('news:read') ? (await http<Page<Article>>(`/articles?category=${category}&size=${size}`)).items : [];

function Quotes({ quotes, reload }: { quotes: Quote[]; reload: () => Promise<void> }) {
  const [filter, setFilter] = useState<'watch' | 'all'>(quotes.some(q => q.watched) ? 'watch' : 'all'), navigate = useNavigate();
  const list = quotes.filter(q => filter === 'all' || q.watched);
  return <section className="card"><header><h2>行情</h2><Seg options={[['watch', '自选'], ['all', '全部']]} value={filter} onChange={setFilter} /></header>
    <div className="scroll">{!list.length ? <Empty>{filter === 'all' ? '还没有证券，请管理员在后台添加' : '还没有自选，在“全部”中点星标添加'}</Empty>
      : <table><thead><tr><th></th><th>名称</th><th className="hide-s">近 30 日</th><th className="r">收盘</th><th className="r">涨跌幅</th><th className="r hide-s">日期</th></tr></thead><tbody>
        {list.map(q => <tr key={q.id} className="go" onClick={() => navigate('/stock/' + q.id)}>
          <td><ActionButton className="star" aria-pressed={q.watched} aria-label={'自选 ' + q.name} action={async () => { await http(`/instruments/${q.id}/watch`, q.watched ? 'DELETE' : 'PUT'); await reload(); }}>{q.watched ? '★' : '☆'}</ActionButton></td>
          <td><Link to={'/stock/' + q.id} onClick={e => e.stopPropagation()}><b>{q.name}</b></Link><div className="small muted">{q.symbol}{q.demo && ' · 模拟'}</div></td><td className="hide-s"><Spark values={q.spark} /></td>
          <td className="r num">{fmt(q.close)}</td><td className={'r num ' + tone(q.changePct)}>{signed(q.changePct)}%</td><td className="r num small muted hide-s">{q.date}</td></tr>)}</tbody></table>}</div></section>;
}

export function MarketPage() {
  const quotes = useLoad(() => http<Quote[]>('/instruments'), []);
  const news = useLoad(() => Promise.all([recent('NEWS', 6), recent('LISTING', 5)]), []);
  return <><h1>市场概览</h1><LoadError error={quotes.error ?? news.error} />
    <div className="cols">{quotes.data ? <Quotes quotes={quotes.data} reload={quotes.reload} /> : <div />}
      {news.data && <div className="stack">
        <section className="card"><header><h2>最新资讯</h2><Link className="small" to="/news">查看全部</Link></header><ArticleList items={news.data[0]} empty="暂无资讯" /></section>
        <section className="card"><header><h2>上市动态</h2><Link className="small" to="/news?tab=LISTING">查看全部</Link></header><ArticleList items={news.data[1]} empty="暂无上市动态" /></section></div>}</div></>;
}
