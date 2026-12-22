import { App as AntApp, ConfigProvider, Result, Spin, theme } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import { useEffect } from 'react';
import { useSession } from '../shared/session';
import { AdminLayout } from './layout/AdminLayout';
import { LoginPage } from './LoginPage';
import { useTheme } from './theme';

export function App() {
  const { me, config, ready, start } = useSession(), dark = useTheme(s => s.dark);
  useEffect(() => { void start(); }, [start]);
  return <ConfigProvider locale={zhCN} theme={{
    algorithm: dark ? theme.darkAlgorithm : theme.defaultAlgorithm,
    token: { colorPrimary: dark ? '#4d8fdc' : '#1b64be' },
    components: { Layout: { headerHeight: 56, headerPadding: '0 16px 0 8px' } },
  }}>
    <AntApp style={{ height: '100%' }}>
      {!ready ? <Spin fullscreen /> : !config ? <Result status="500" title="无法连接服务器" subTitle="请稍后刷新" /> : me ? <AdminLayout key={me.id} /> : <LoginPage />}
    </AntApp>
  </ConfigProvider>;
}
