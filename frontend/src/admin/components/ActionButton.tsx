import { Button, type ButtonProps, Popconfirm } from 'antd';
import { useState } from 'react';
import { useRun } from '../useRun';

/** 执行异步操作的按钮：执行中显示加载，可要求先确认。 */
export function ActionButton({ action, done, confirm, ...rest }: { action: () => Promise<unknown>; done?: string; confirm?: string } & Omit<ButtonProps, 'onClick'>) {
  const run = useRun(), [busy, setBusy] = useState(false);
  const go = async () => { setBusy(true); await run(action, done); setBusy(false); };
  return confirm
    ? <Popconfirm title={confirm} onConfirm={go}><Button loading={busy} {...rest} /></Popconfirm>
    : <Button loading={busy} onClick={go} {...rest} />;
}
