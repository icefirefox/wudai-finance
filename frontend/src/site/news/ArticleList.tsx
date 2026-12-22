import { when } from '../../shared/format';
import { Empty, safeUrl } from '../ui';

export interface Article { id: number; title: string; url: string; source: string; summary: string | null; excerpt: string | null; publishedAt: string; importance: number; sentiment: keyof typeof SENTIMENT | null; symbols: string[] }
const SENTIMENT = { POSITIVE: '偏利好', NEGATIVE: '偏利空', NEUTRAL: '中性' };

/** 资讯条目列表，供多个页面使用。 */
export function ArticleList({ items, empty }: { items: Article[]; empty: string }) {
  if (!items.length) return <Empty>{empty}</Empty>;
  return items.map(a => <article key={a.id} className="item">
    <a className="title" href={safeUrl(a.url)} target="_blank" rel="noopener noreferrer">{a.title}</a>
    {(a.summary || a.excerpt) && <p className="small">{a.summary || a.excerpt}</p>}
    <div className="row small muted"><span>{a.source}</span><span>{when(a.publishedAt)}</span>
      {a.importance >= 4 && <span className="tag on">重要</span>}
      {a.sentiment && <span className="tag">{SENTIMENT[a.sentiment]}</span>}
      {a.symbols.map(s => <span key={s} className="tag">{s}</span>)}</div>
  </article>);
}
