import { useState } from 'react';
import { useSearchParams } from 'react-router';
import { when } from '../../shared/format';
import { http } from '../../shared/http';
import type { Page } from '../../shared/types';
import { useLoad } from '../../shared/useLoad';
import { InstrumentOptions } from '../market/InstrumentOptions';
import type { Quote } from '../market/types';
import { Empty, Form, LoadError, toast } from '../ui';

interface Question { id: number; content: string; instrument: string | null; answer: string | null; createdAt: string }

export function AskPage() {
  const [params, setParams] = useSearchParams(), [round, setRound] = useState(0);
  const { data, error, reload } = useLoad(() => Promise.all([http<Quote[]>('/instruments'), http<Page<Question>>('/questions')]), []);
  if (!data) return <LoadError error={error} />;
  const [quotes, mine] = data;
  return <><h1>提问</h1>
    <section className="card"><Form key={round} submit={async f => {
      await http('/questions', 'POST', { content: f.content, instrumentId: f.instrumentId ? +f.instrumentId : null });
      toast('已提交');
      setParams({}, { replace: true });
      setRound(round + 1);
      await reload();
    }} actions={<><button className="btn primary">提交问题</button><span className="small muted">我们整理好资料后会回复到你的消息里。</span></>}>
      <label className="field">你想了解什么？<textarea name="content" required maxLength={2000} placeholder="例如：最近的利率决议对银行股有什么影响？" /></label>
      <div className="row"><label className="field" style={{ maxWidth: 280 }}>相关证券<select name="instrumentId" defaultValue={params.get('instrument') ?? ''}><InstrumentOptions list={quotes} /></select></label></div>
    </Form></section>
    <section className="card"><header><h2>我的问题</h2></header>{mine.items.length ? mine.items.map(q => <div key={q.id} className="item">
      <div className="row between"><span className="small muted">{when(q.createdAt)}{q.instrument && ' · ' + q.instrument}</span><span className={'tag ' + (q.answer ? 'on' : '')}>{q.answer ? '已回复' : '整理中'}</span></div>
      <p className="title pre">{q.content}</p>{q.answer && <details><summary className="small">查看回复</summary><p className="pre">{q.answer}</p></details>}</div>) : <Empty>还没有提过问题</Empty>}</section></>;
}
