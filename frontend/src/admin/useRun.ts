import { App } from 'antd';

/** 执行操作并提示结果；失败时显示原因并返回 false。 */
export function useRun() {
  const { message } = App.useApp();
  return async (fn: () => Promise<unknown>, done?: string) => {
    try {
      await fn();
      if (done) message.success(done);
      return true;
    } catch (e) {
      message.error((e as Error).message);
      return false;
    }
  };
}
