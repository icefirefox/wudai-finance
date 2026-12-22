import { when } from '../../shared/format';
import { http } from '../../shared/http';
import type { Page } from '../../shared/types';
import { ActionButton, Empty, LoadError, toast } from '../ui';
import { useMore } from '../useMore';
import { useUnread } from './unread';

const KIND = { REMINDER: '提醒', ANSWER: '回复', BROADCAST: '简报' };
interface Message { id: number; kind: keyof typeof KIND; title: string; body: string; read: boolean; createdAt: string }

export function InboxPage() {
  const { items, setItems, hasMore, error, more } = useMore(page => http<Page<Message>>('/messages?page=' + page), []), refresh = useUnread(s => s.refresh);
  const markRead = (id?: number) => setItems(list => list?.map(m => id === undefined || m.id === id ? { ...m, read: true } : m));
  const open = async (m: Message) => {
    if (m.read) return;
    markRead(m.id);
    try { await http(`/messages/${m.id}/read`, 'POST'); await refresh(); } catch (e) { toast((e as Error).message); }
  };
  return <><div className="row between"><h1>消息</h1><ActionButton action={async () => { await http('/messages/read-all', 'POST'); markRead(); await refresh(); }}>全部标为已读</ActionButton></div>
    <LoadError error={error} />
    {items && <section className="card">{items.length ? items.map(m => <details key={m.id} className={'msg ' + (m.read ? '' : 'unread')} onToggle={e => { if (e.currentTarget.open) void open(m); }}>
      <summary><i className="dot" /><span className="tag">{KIND[m.kind]}</span><span className="title">{m.title}</span><span className="small muted num">{when(m.createdAt)}</span></summary><p className="pre" style={{ padding: '12px 0 0 18px' }}>{m.body}</p></details>) : <Empty>还没有消息</Empty>}
      {hasMore && <div className="row" style={{ justifyContent: 'center' }}><ActionButton action={more}>加载更多</ActionButton></div>}</section>}</>;
}
