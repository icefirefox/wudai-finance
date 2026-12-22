import { type DependencyList, useCallback, useEffect, useRef, useState } from 'react';

/** 加载数据；依赖变化时重新加载，较早的请求晚返回时忽略。刷新期间保留旧数据。 */
export function useLoad<T>(fn: () => Promise<T>, deps: DependencyList) {
  const [state, setState] = useState<{ data?: T; error?: string; loading: boolean }>({ loading: true });
  const seq = useRef(0);
  const reload = useCallback(async () => {
    const mine = ++seq.current;
    setState(s => ({ ...s, loading: true }));
    try {
      const data = await fn();
      if (mine === seq.current) setState({ data, loading: false });
    } catch (e) {
      if (mine === seq.current) setState(s => ({ ...s, error: (e as Error).message, loading: false }));
    }
  }, deps);
  useEffect(() => {
    void reload();
    return () => { seq.current++; };
  }, [reload]);
  return { ...state, reload };
}
