import { type FormEvent, useState } from 'react';
import { useSearchParams } from 'react-router';
import { http, query } from '../../shared/http';
import type { Page } from '../../shared/types';
import { ActionButton, LoadError, Seg } from '../ui';
import { useMore } from '../useMore';
import { type Article, ArticleList } from './ArticleList';

const TABS: [string, string][] = [['NEWS', '新闻'], ['LISTING', '上市动态'], ['FILING', '公司公告']];

export function NewsPage() {
  const [params, setParams] = useSearchParams(), wanted = params.get('tab');
  const tab = TABS.some(([k]) => k === wanted) ? wanted! : 'NEWS', [q, setQ] = useState('');
  const { items, hasMore, error, more } = useMore(page => http<Page<Article>>('/articles' + query({ category: tab, q, page })), [tab, q]);
  const search = (e: FormEvent<HTMLFormElement>) => { e.preventDefault(); setQ(String(new FormData(e.currentTarget).get('q'))); };
  return <><h1>资讯</h1>
    <div className="row between"><Seg options={TABS} value={tab} onChange={v => setParams({ tab: v }, { replace: true })} />
      <form className="row" role="search" onSubmit={search}><input name="q" placeholder="搜索标题或摘要" aria-label="搜索资讯" maxLength={60} style={{ width: 220 }} /><button className="btn">搜索</button></form></div>
    <LoadError error={error} />
    {items && <section className="card"><ArticleList items={items} empty={q ? '没有匹配的资讯' : '暂无内容'} />{hasMore && <div className="row" style={{ justifyContent: 'center' }}><ActionButton action={more}>加载更多</ActionButton></div>}</section>}</>;
}
