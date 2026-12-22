package com.wudaifinance.client.mail;

import com.wudaifinance.config.properties.AppProperties;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class Mailer {
    private final JavaMailSender sender;
    private final String from;
    private final boolean enabled;

    public Mailer(ObjectProvider<JavaMailSender> sender, AppProperties props, @Value("${spring.mail.host:}") String host) {
        this.sender = sender.getIfAvailable();
        this.from = props.mailFrom();
        this.enabled = this.sender != null && !host.isBlank() && !from.isBlank();
    }

    public boolean enabled() {
        return enabled;
    }

    public void send(String to, String subject, String text, String unsubscribeUrl) {
        if (!enabled) throw new IllegalStateException("邮件服务未配置");
        try {
            MimeMessage m = sender.createMimeMessage();
            MimeMessageHelper h = new MimeMessageHelper(m, "UTF-8");
            h.setFrom(from);
            h.setTo(to);
            h.setSubject(subject);
            h.setText(unsubscribeUrl == null ? text : text + "\n\n——\n不想再收到简报邮件：" + unsubscribeUrl);
            if (unsubscribeUrl != null) m.setHeader("List-Unsubscribe", "<" + unsubscribeUrl + ">");
            sender.send(m);
        } catch (MessagingException e) {
            throw new IllegalStateException(e);
        }
    }
}
