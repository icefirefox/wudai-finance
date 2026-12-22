import { App, Alert, Button, Card, Checkbox, Descriptions, Drawer, Flex, Input, Segmented, Space, Table, Tag } from 'antd';
import { useState } from 'react';
import { dateTime } from '../../shared/format';
import { http, query } from '../../shared/http';
import { useSession } from '../../shared/session';
import type { Page } from '../../shared/types';
import { useLoad } from '../../shared/useLoad';
import { ActionButton } from '../components/ActionButton';
import type { Question } from '../types';

const PlanTag = ({ plan }: { plan: Question['plan'] }) => <Tag color={plan === 'PRO' ? 'gold' : undefined}>{plan === 'PRO' ? '付费' : '免费'}</Tag>;

function Reply({ q, close, sent }: { q: Question; close: () => void; sent: () => Promise<void> }) {
  const [answer, setAnswer] = useState(q.answer ?? q.aiDraft ?? ''), [email, setEmail] = useState(true), { modal } = App.useApp();
  const ai = useSession(s => s.config!.aiEnabled), done = q.status === 'ANSWERED';
  const draft = async () => {
    if (answer.trim() && !(await modal.confirm({ title: '用新草稿覆盖当前内容？' }))) return;
    setAnswer((await http<{ draft: string }>(`/admin/questions/${q.id}/draft`, 'POST')).draft);
  };
  return <Drawer open title={done ? '查看提问' : '回复提问'} size={640} onClose={close} mask={{ closable: done }} footer={!done && <Flex justify="space-between" align="center" wrap gap={8}>
    <Checkbox checked={email} onChange={e => setEmail(e.target.checked)}>同时发邮件</Checkbox>
    <Space><ActionButton action={draft}>{ai ? '用 AI 起草' : '汇总数据起草'}</ActionButton>
      <ActionButton type="primary" disabled={!answer.trim()} done="已回复" action={async () => { await http(`/admin/questions/${q.id}/answer`, 'POST', { answer, email }); close(); await sent(); }}>发送回复</ActionButton></Space></Flex>}>
    <Descriptions column={1} size="small" items={[
      { key: 'u', label: '用户', children: <>{q.userName}（{q.userEmail}）　<PlanTag plan={q.plan} /></> },
      { key: 't', label: '时间', children: dateTime(q.createdAt) }, ...(q.instrument ? [{ key: 'i', label: '相关证券', children: q.instrument }] : []),
      { key: 'q', label: '问题', children: <p className="pre"><b>{q.content}</b></p> },
    ]} style={{ marginBottom: 16 }} />
    {done ? <p className="pre">{q.answer}</p> : <Input.TextArea value={answer} onChange={e => setAnswer(e.target.value)} maxLength={20000} showCount autoSize={{ minRows: 14, maxRows: 26 }} placeholder="回复内容" aria-label="回复内容" />}
  </Drawer>;
}

export default function QuestionPage() {
  const [status, setStatus] = useState<Question['status']>('OPEN'), [page, setPage] = useState({ page: 0, size: 20 }), [current, setCurrent] = useState<Question>();
  const { data, error, loading, reload } = useLoad(() => http<Page<Question>>('/admin/questions' + query({ status, ...page })), [status, page]);
  return <Card variant="borderless" title="用户提问" extra={<Segmented options={[{ value: 'OPEN', label: '待处理' }, { value: 'ANSWERED', label: '已回复' }]} value={status} onChange={v => { setStatus(v as Question['status']); setPage({ ...page, page: 0 }); }} />}>
    {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
    <Table<Question> rowKey="id" loading={loading} dataSource={data?.items} scroll={{ x: 860 }} pagination={{ current: page.page + 1, pageSize: page.size, total: data?.totalElements, showTotal: n => `共 ${n} 条`, showSizeChanger: true, onChange: (p, size) => setPage({ page: p - 1, size }) }} columns={[
      { title: '问题', dataIndex: 'content', ellipsis: true },
      { title: '相关证券', dataIndex: 'instrument', width: 160, ellipsis: true, render: (v: string | null) => v ?? '–' },
      { title: '用户', width: 200, render: (_, q) => <><div>{q.userName}</div><small style={{ opacity: .65 }}>{q.userEmail}</small></> },
      { title: '套餐', dataIndex: 'plan', width: 80, render: v => <PlanTag plan={v} /> },
      { title: '提问时间', dataIndex: 'createdAt', width: 160, render: dateTime },
      { title: '操作', width: 80, render: (_, q) => <Button type="link" size="small" onClick={() => setCurrent(q)}>{q.status === 'OPEN' ? '回复' : '查看'}</Button> },
    ]} />
    {current && <Reply key={current.id} q={current} close={() => setCurrent(undefined)} sent={reload} />}
  </Card>;
}
