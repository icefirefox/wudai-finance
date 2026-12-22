import { useState } from 'react';
import { expiryOf } from '../../shared/format';
import { http } from '../../shared/http';
import { useSession } from '../../shared/session';
import { storage } from '../../shared/storage';
import type { Me } from '../../shared/types';
import { applyTheme } from '../theme';
import { ActionButton, Form, Seg, toast, ZoneOptions } from '../ui';

function PrefSeg({ name, initial, options }: { name: string; initial: string; options: [string, string][] }) {
  const [value, setValue] = useState(storage.get(name) ?? initial);
  return <Seg options={options} value={value} onChange={v => { storage.set(name, v); setValue(v); applyTheme(); }} />;
}

export function SettingsPage() {
  const { me, config, logout } = useSession(), u = me!;
  return <><h1>设置</h1>
    <section className="card"><header><h2>账号</h2><button className="btn" id="logout" onClick={logout}>退出登录</button></header>
      <p>{u.email} <span className={'tag ' + (u.emailVerified ? 'on' : '')}>{u.emailVerified ? '已验证' : '未验证'}</span> {!u.emailVerified && config!.mailEnabled && <ActionButton className="btn link" action={async () => { await http('/auth/resend-verification', 'POST'); toast('验证邮件已发送'); }}>重新发送验证邮件</ActionButton>}</p>
      <p className="muted">{u.plan === 'PRO' ? '付费用户' + (u.planExpiresAt ? '，到期时间 ' + expiryOf(u.planExpiresAt) : '') : '免费用户'}，可用 {u.taskQuota} 个定时提醒</p></section>
    <section className="card"><header><h2>个人资料</h2></header>
      <Form submit={async f => { useSession.setState({ me: await http<Me>('/auth/me', 'PUT', { ...f, digestOptIn: !!f.digestOptIn }) }); toast('已保存'); }} actions={<button className="btn primary">保存</button>}>
        <div className="row"><label className="field">昵称<input name="displayName" required maxLength={60} defaultValue={u.displayName} /></label><label className="field">时区<select name="timeZone" defaultValue={u.timeZone}><ZoneOptions selected={u.timeZone} /></select></label></div>
        <label className="check"><input type="checkbox" name="digestOptIn" defaultChecked={u.digestOptIn} />通过邮件接收市场简报</label>
      </Form></section>
    <section className="card"><header><h2>显示</h2></header><div className="stack">
      <div className="row"><span>涨跌颜色</span><PrefSeg name="updown" initial="red" options={[['red', '红涨绿跌'], ['green', '绿涨红跌']]} /></div>
      <div className="row"><span>外观</span><PrefSeg name="theme" initial="auto" options={[['auto', '跟随系统'], ['light', '浅色'], ['dark', '深色']]} /></div></div></section></>;
}
