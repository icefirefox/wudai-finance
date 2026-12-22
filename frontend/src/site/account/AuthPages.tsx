import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router';
import { http } from '../../shared/http';
import { useSession } from '../../shared/session';
import { Form } from '../ui';

/** 登录与注册。未登录时在原地址显示登录，登录后即回到原页面。 */
export function Login({ register = false }: { register?: boolean }) {
  const config = useSession(s => s.config)!, login = useSession(s => s.login), navigate = useNavigate();
  return <div className="auth"><div className="card stack">
    <div className="row"><img src="/favicon.svg" width="30" height="30" alt="" /><h1>无待金融</h1></div>
    <p className="muted">{register ? `创建账号，免费使用 ${config.freeTasks} 个定时提醒。` : '登录后查看行情、资讯和你的提醒。'}</p>
    <Form submit={async f => {
      if (register) await http('/auth/register', 'POST', { ...f, timeZone: Intl.DateTimeFormat().resolvedOptions().timeZone || 'Asia/Shanghai' });
      await login(f.email, f.password);
      if (register) navigate('/');
    }} actions={<button className="btn primary" style={{ flex: 1 }}>{register ? '注册' : '登录'}</button>}>
      {register && <label className="field">昵称<input name="displayName" required maxLength={60} autoComplete="nickname" /></label>}
      <label className="field">邮箱<input name="email" type="email" required autoComplete="email" /></label>
      <label className="field">密码<input name="password" type="password" required minLength={register ? 8 : 1} maxLength={72} autoComplete={register ? 'new-password' : 'current-password'} />{register && <span className="muted small">至少 8 位</span>}</label>
    </Form>
    <p className="small">{register ? <>已有账号？<Link to="/login">登录</Link></> : <>还没有账号？<Link to="/register">注册</Link></>}</p>
  </div></div>;
}

/** 邮件中的验证、退订链接：需要点按钮确认，避免邮箱的链接预扫描误触发。 */
function EmailAction({ path, title, button, done }: { path: string; title: string; button: string; done: string }) {
  const [params] = useSearchParams(), [finished, setFinished] = useState(false), { me, refresh } = useSession();
  return <div className="auth"><div className="card stack">
    <h1>{finished ? done : title}</h1>
    {!finished && <Form submit={async () => {
      await http(path, 'POST', { token: params.get('token') ?? '' });
      setFinished(true);
      if (me) await refresh();
    }} actions={<button className="btn primary" style={{ flex: 1 }}>{button}</button>} />}
    <Link to="/">返回首页</Link>
  </div></div>;
}
export const Verify = () => <EmailAction path="/auth/verify" title="验证邮箱" button="确认验证" done="邮箱已验证" />;
export const Unsubscribe = () => <EmailAction path="/auth/unsubscribe" title="退订简报邮件" button="确认退订" done="已退订，不会再收到简报邮件" />;
