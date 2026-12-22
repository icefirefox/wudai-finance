import type { Quote } from './types';

/** 证券下拉选项，供多个页面使用。 */
export const InstrumentOptions = ({ list }: { list: Quote[] }) => <><option value="">不指定</option>{list.map(i => <option key={i.id} value={i.id}>{i.symbol} {i.name}</option>)}</>;
