import { SendOutlined } from '@ant-design/icons';
import { App, Button, Card, Checkbox, Col, Form, Input, Radio, Row, Space, Typography } from 'antd';
import { useState } from 'react';
import { dateOf } from '../../shared/format';
import { http } from '../../shared/http';
import { useSession } from '../../shared/session';
import { ActionButton } from '../components/ActionButton';
import { useRun } from '../useRun';

interface Broadcast { title: string; body: string; proOnly: boolean; email: boolean }

export default function BroadcastPage() {
  const [form] = Form.useForm<Broadcast>(), { message, modal } = App.useApp(), run = useRun(), ai = useSession(s => s.config!.aiEnabled), [busy, setBusy] = useState(false);
  const title = Form.useWatch('title', form), body = Form.useWatch('body', form);
  const draft = async () => {
    if (form.getFieldValue('body')?.trim() && !(await modal.confirm({ title: '用新草稿覆盖当前内容？' }))) return;
    const r = await http<{ draft: string }>('/admin/broadcasts/draft', 'POST');
    form.setFieldsValue({ body: r.draft, title: form.getFieldValue('title') || '市场简报 ' + dateOf(new Date()) });
  };
  const send = async (b: Broadcast) => {
    if (!(await modal.confirm({ title: `确定发送给${b.proOnly ? '付费用户' : '所有用户'}？`, content: '发出后不能撤回。', okText: '发送' }))) return;
    setBusy(true);
    await run(async () => {
      const r = await http<{ recipients: number }>('/admin/broadcasts', 'POST', b);
      form.resetFields();
      message.success(`已发送给 ${r.recipients} 人`);
    });
    setBusy(false);
  };
  return <Row gutter={[16, 16]}>
    <Col xs={24} xl={14}><Card variant="borderless" title="群发消息" extra={<ActionButton action={draft}>{ai ? '用 AI 生成市场简报' : '汇总最新资讯'}</ActionButton>}>
      <Form form={form} layout="vertical" initialValues={{ proOnly: false, email: true }} onFinish={send}>
        <Form.Item name="title" label="标题" rules={[{ required: true, whitespace: true, message: '请填写标题' }]}><Input maxLength={200} showCount /></Form.Item>
        <Form.Item name="body" label="正文" rules={[{ required: true, whitespace: true, message: '请填写正文' }]}><Input.TextArea maxLength={20000} showCount autoSize={{ minRows: 14, maxRows: 28 }} /></Form.Item>
        <Form.Item name="proOnly" label="接收人"><Radio.Group options={[{ value: false, label: '所有用户' }, { value: true, label: '仅付费用户' }]} /></Form.Item>
        <Form.Item name="email" valuePropName="checked"><Checkbox>同时发邮件给已订阅简报的用户</Checkbox></Form.Item>
        <Space><Button type="primary" htmlType="submit" icon={<SendOutlined />} loading={busy}>发送</Button><Button onClick={() => form.resetFields()}>清空</Button></Space>
      </Form></Card></Col>
    <Col xs={24} xl={10}><Card variant="borderless" title="预览">{title || body ? <><Typography.Title level={5} style={{ marginTop: 0 }}>{title}</Typography.Title><p className="pre">{body}</p></> : <Typography.Text type="secondary">用户在消息中看到的内容会显示在这里。</Typography.Text>}</Card></Col>
  </Row>;
}
