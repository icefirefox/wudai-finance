package com.wudaifinance.mail.api;

public interface Mailer {

    /** 邮件服务是否已配置。 */
    boolean enabled();

    /** 立即发送，失败时抛出异常。unsubscribeUrl 可为 null。 */
    void send(String to, String subject, String text, String unsubscribeUrl);
}
