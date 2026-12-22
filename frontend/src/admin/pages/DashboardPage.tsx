import { BellOutlined, CrownOutlined, MessageOutlined, TeamOutlined } from '@ant-design/icons';
import { Alert, Button, Card, Col, Empty, Flex, Row, Statistic, Table, theme } from 'antd';
import { type ReactNode, useMemo } from 'react';
import { useNavigate } from 'react-router';
import { EChart } from '../../shared/EChart';
import { when } from '../../shared/format';
import { http } from '../../shared/http';
import { can } from '../../shared/session';
import type { Page } from '../../shared/types';
import { useLoad } from '../../shared/useLoad';
import { useTheme } from '../theme';
import type { Dashboard, Question } from '../types';

function Trend({ days }: { days: Dashboard['days'] }) {
  const { token } = theme.useToken(), dark = useTheme(s => s.dark);
  const option = useMemo(() => {
    const line = (name: string, data: number[], color: string) => ({ name, type: 'line', data, symbolSize: 8, showSymbol: false, lineStyle: { width: 2, color }, itemStyle: { color } });
    return {
      animation: false,
      aria: { enabled: true, label: { description: '最近 30 天每天的新注册用户数和提问数' } },
      grid: { left: 4, right: 12, top: 36, bottom: 4, outerBoundsMode: 'same' },
      legend: { top: 0, left: 0, icon: 'roundRect', itemWidth: 12, itemHeight: 4, textStyle: { color: token.colorTextSecondary } },
      tooltip: { trigger: 'axis', confine: true, backgroundColor: token.colorBgElevated, borderColor: token.colorBorderSecondary, textStyle: { color: token.colorText, fontSize: 13 } },
      xAxis: { type: 'category', boundaryGap: false, data: days.map(d => d.date.slice(5)), axisLine: { lineStyle: { color: token.colorBorder } }, axisTick: { show: false }, axisLabel: { color: token.colorTextSecondary } },
      yAxis: { type: 'value', minInterval: 1, axisLabel: { color: token.colorTextSecondary }, splitLine: { lineStyle: { color: token.colorBorderSecondary } } },
      series: [line('新注册', days.map(d => d.registrations), dark ? '#338ced' : '#257de0'), line('提问', days.map(d => d.questions), dark ? '#d28e05' : '#f2a600')],
    };
  }, [days, token, dark]);
  return <EChart option={option} style={{ height: 300 }} />;
}

export default function DashboardPage() {
  const navigate = useNavigate(), answer = can('question:answer');
  const { data, error, loading } = useLoad(() => Promise.all([http<Dashboard>('/admin/dashboard'), answer ? http<Page<Question>>('/admin/questions?status=OPEN&size=6') : null]), [answer]);
  if (error && !data) return <Alert type="error" showIcon title={error} />;
  const [d, open] = data ?? [];
  const stats: [string, number | undefined, ReactNode, string][] = [
    ['用户总数', d?.users, <TeamOutlined />, '#257de0'], ['付费用户', d?.paidUsers, <CrownOutlined />, '#f2a600'],
    ['待处理提问', d?.openQuestions, <MessageOutlined />, '#6a4ce2'], ['启用中的提醒', d?.activeReminders, <BellOutlined />, '#1a9c8c'],
  ];
  return <Flex vertical gap={16}>
    <Row gutter={[16, 16]}>{stats.map(([title, value, icon, color]) => <Col key={title} xs={12} xl={6}><Card variant="borderless" styles={{ body: { display: 'flex', alignItems: 'center', gap: 16 } }}>
      <span aria-hidden style={{ display: 'grid', placeItems: 'center', width: 48, height: 48, borderRadius: 10, fontSize: 24, color, background: color + '1f', flex: 'none' }}>{icon}</span>
      <Statistic title={title} value={value} loading={!data} /></Card></Col>)}</Row>
    <Row gutter={[16, 16]}>
      <Col xs={24} xl={answer ? 14 : 24}><Card variant="borderless" title="最近 30 天" loading={!data} style={{ height: '100%' }}>{d && <Trend days={d.days} />}</Card></Col>
      {answer && <Col xs={24} xl={10}><Card variant="borderless" title="待处理提问" extra={<Button type="link" onClick={() => navigate('/questions')}>查看全部</Button>} style={{ height: '100%' }}>
        <Table<Question> rowKey="id" size="small" pagination={false} loading={loading && !data} dataSource={open?.items} locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="没有待处理的问题" /> }} columns={[
          { title: '问题', dataIndex: 'content', ellipsis: true }, { title: '用户', dataIndex: 'userName', width: 100, ellipsis: true }, { title: '时间', dataIndex: 'createdAt', width: 120, render: when },
        ]} /></Card></Col>}
    </Row>
  </Flex>;
}
