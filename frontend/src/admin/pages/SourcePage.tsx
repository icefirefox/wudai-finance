import { CloudDownloadOutlined, PlusOutlined } from '@ant-design/icons';
import { Alert, Badge, Button, Card, Form, Input, Select, Space, Switch, Table, Typography } from 'antd';
import { useState } from 'react';
import { dateTime } from '../../shared/format';
import { http } from '../../shared/http';
import { useLoad } from '../../shared/useLoad';
import { ActionButton } from '../components/ActionButton';
import { FormModal } from '../components/FormModal';
import type { Source } from '../types';
import { useRun } from '../useRun';

const CATEGORY = { NEWS: '新闻', LISTING: '上市动态', FILING: '公司公告' };

export default function SourcePage() {
  const { data, error, loading, reload } = useLoad(() => http<Source[]>('/admin/sources'), []), [adding, setAdding] = useState(false), run = useRun();
  return <Card variant="borderless" title="资讯来源" extra={<Space wrap><ActionButton icon={<CloudDownloadOutlined />} done="已开始抓取，稍后刷新查看" action={() => http('/admin/sources/collect', 'POST')}>立即抓取</ActionButton><Button type="primary" icon={<PlusOutlined />} onClick={() => setAdding(true)}>添加来源</Button></Space>}>
    {error && <Alert type="error" showIcon title={error} style={{ marginBottom: 16 }} />}
    <Table<Source> rowKey="id" loading={loading} dataSource={data} scroll={{ x: 860 }} pagination={false} columns={[
      { title: '名称', dataIndex: 'name' }, { title: '分类', dataIndex: 'category', width: 110, render: (c: Source['category']) => CATEGORY[c], filters: Object.entries(CATEGORY).map(([value, text]) => ({ value, text })), onFilter: (v, s) => s.category === v },
      { title: '地址', dataIndex: 'url', ellipsis: true, render: (u: string) => <Typography.Text copyable={{ text: u }} ellipsis>{u}</Typography.Text> }, { title: '上次成功', dataIndex: 'fetchedAt', width: 160, render: dateTime },
      { title: '状态', width: 260, render: (_, s) => !s.enabled ? <Badge status="default" text="已停用" /> : s.lastError ? <Badge status="error" text={s.lastError} /> : s.fetchedAt ? <Badge status="success" text="正常" /> : <Badge status="processing" text="等待抓取" /> },
      { title: '启用', width: 80, render: (_, s) => <Switch size="small" checked={s.enabled} aria-label={'启用 ' + s.name} onChange={enabled => run(async () => { await http(`/admin/sources/${s.id}/enabled`, 'PUT', { enabled }); await reload(); })} /> },
    ]} />
    {adding && <FormModal<{ name: string; url: string; category: string }> title="添加资讯来源" initial={{ category: 'NEWS' }} close={() => setAdding(false)} submit={async v => { await http('/admin/sources', 'POST', v); await reload(); }}>
      <Form.Item name="name" label="名称" rules={[{ required: true, whitespace: true, message: '请填写名称' }]}><Input maxLength={100} /></Form.Item>
      <Form.Item name="url" label="RSS 或 Atom 地址" extra="添加前请确认该来源允许对外展示。" rules={[{ required: true, message: '请填写地址' }, { type: 'url', message: '地址格式不正确' }]}><Input placeholder="https://" /></Form.Item>
      <Form.Item name="category" label="分类"><Select options={Object.entries(CATEGORY).map(([value, label]) => ({ value, label }))} /></Form.Item></FormModal>}
  </Card>;
}
