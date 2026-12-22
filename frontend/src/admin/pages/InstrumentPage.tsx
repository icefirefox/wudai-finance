import { PlusOutlined, SyncOutlined } from '@ant-design/icons';
import { Alert, Badge, Button, Card, Form, Input, Space, Table } from 'antd';
import { useState } from 'react';
import { dateTime } from '../../shared/format';
import { http } from '../../shared/http';
import { useLoad } from '../../shared/useLoad';
import { ActionButton } from '../components/ActionButton';
import { FormModal } from '../components/FormModal';
import type { Instrument } from '../types';

export default function InstrumentPage() {
  const { data, error, loading, reload } = useLoad(() => http<Instrument[]>('/admin/instruments'), []), [adding, setAdding] = useState(false), [q, setQ] = useState('');
  const list = data?.filter(i => (i.symbol + i.name).toLowerCase().includes(q.trim().toLowerCase()));
  return <Card variant="borderless" title="证券管理" extra={<Space wrap><Input.Search placeholder="搜索代码或名称" allowClear onChange={e => setQ(e.target.value)} style={{ width: 200 }} />
    <ActionButton icon={<SyncOutlined />} done="已开始更新，稍后刷新查看" action={() => http('/admin/instruments/sync', 'POST')}>更新行情</ActionButton><Button type="primary" icon={<PlusOutlined />} onClick={() => setAdding(true)}>添加证券</Button></Space>}>
    {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
    <Table<Instrument> rowKey="id" loading={loading} dataSource={list} scroll={{ x: 760 }} pagination={{ defaultPageSize: 20, showTotal: n => `共 ${n} 条` }} columns={[
      { title: '代码', dataIndex: 'symbol', sorter: (a, b) => a.symbol.localeCompare(b.symbol) }, { title: '名称', dataIndex: 'name' }, { title: '交易所', dataIndex: 'exchange', render: (v: string) => v || '–' }, { title: '数据来源', dataIndex: 'provider' },
      { title: '更新时间', dataIndex: 'syncedAt', render: dateTime }, { title: '状态', render: (_, i) => i.syncError ? <Badge status="error" text={i.syncError} /> : i.syncedAt ? <Badge status="success" text="正常" /> : <Badge status="default" text="等待更新" /> },
    ]} />
    {adding && <FormModal<{ symbol: string; exchange: string; name: string; currency: string }> title="添加证券" initial={{ exchange: '', currency: '' }} close={() => setAdding(false)} submit={async v => { await http('/admin/instruments', 'POST', v); await reload(); }}>
      <Form.Item name="symbol" label="代码" rules={[{ required: true, whitespace: true, message: '请填写代码' }]}><Input maxLength={24} /></Form.Item>
      <Form.Item name="name" label="名称" rules={[{ required: true, whitespace: true, message: '请填写名称' }]}><Input maxLength={120} /></Form.Item>
      <Form.Item name="exchange" label="交易所" extra="可留空"><Input maxLength={24} /></Form.Item>
      <Form.Item name="currency" label="币种" extra="可留空"><Input maxLength={8} /></Form.Item></FormModal>}
  </Card>;
}
