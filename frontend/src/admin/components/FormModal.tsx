import { App, Form, Modal } from 'antd';
import { type ReactNode, useState } from 'react';

/** 新增、修改共用的弹窗：校验、提交、防重复点击和错误提示。open 时才挂载，因此每次都是新表单。 */
export function FormModal<T extends object>({ title, initial, submit, close, width, readOnly, children }: {
  title: string; initial: Partial<T>; submit: (values: T) => Promise<unknown>; close: () => void; width?: number; readOnly?: boolean; children: ReactNode;
}) {
  const [form] = Form.useForm<T>(), [busy, setBusy] = useState(false), { message } = App.useApp();
  const finish = async (values: T) => {
    setBusy(true);
    try {
      await submit(values);
      message.success('已保存');
      close();
    } catch (e) {
      message.error((e as Error).message);
      setBusy(false);
    }
  };
  return <Modal open title={title} width={width} onCancel={close} onOk={form.submit} okText="保存" confirmLoading={busy} mask={{ closable: false }} okButtonProps={{ style: readOnly ? { display: 'none' } : undefined }} cancelText={readOnly ? '关闭' : '取消'}>
    <Form form={form} layout="vertical" initialValues={initial} onFinish={finish} disabled={readOnly} style={{ marginTop: 16 }}>{children}</Form>
  </Modal>;
}
