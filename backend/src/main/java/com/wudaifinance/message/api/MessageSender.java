package com.wudaifinance.message.api;

/** 站内消息与邮件的统一出口。 */
public interface MessageSender {

    /** 发给一个用户。邮件发不出去时改放站内，避免消息凭空消失。 */
    void deliver(Long userId, MessageKind kind, String title, String body, boolean inbox, boolean email);

    /** 群发，返回人数。所有目标用户都有站内消息，邮件只发给已验证且主动订阅的用户。 */
    int broadcast(String title, String body, boolean proOnly, boolean email);
}
