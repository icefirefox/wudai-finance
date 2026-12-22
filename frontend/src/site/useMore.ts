import { type DependencyList, useEffect, useRef, useState } from 'react';
import type { Page } from '../shared/types';

/** “加载更多”式的分页列表；依赖变化时从第一页重新加载。 */
export function useMore<T>(fetchPage: (page: number) => Promise<Page<T>>, deps: DependencyList) {
  const [items, setItems] = useState<T[]>(), [hasMore, setHasMore] = useState(false), [error, setError] = useState<string>();
  const seq = useRef(0), page = useRef(0);
  const load = async (reset: boolean) => {
    const mine = reset ? ++seq.current : seq.current;
    if (reset) page.current = 0;
    const r = await fetchPage(page.current);
    if (mine !== seq.current) return;
    setItems(old => reset ? r.items : [...(old ?? []), ...r.items]);
    setHasMore(++page.current < r.totalPages);
    setError(undefined);
  };
  useEffect(() => {
    load(true).catch(e => setError((e as Error).message));
    return () => { seq.current++; };
  }, deps);
  return { items, setItems, hasMore, error, more: () => load(false) };
}
