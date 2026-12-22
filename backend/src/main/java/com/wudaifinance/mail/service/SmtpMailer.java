package com.wudaifinance.mail.service;

import com.wudaifinance.mail.api.Mailer;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class SmtpMailer implements Mailer {
    private final JavaMailSender sender;
    private final String from;
    private final boolean enabled;

    public SmtpMailer(ObjectProvider<JavaMailSender> sender, @Value("${wudai.mail-from:}") String from, @Value("${spring.mail.host:}") String host) {
        this.sender = sender.getIfAvailable();
        this.from = from;
        this.enabled = this.sender != null && !host.isBlank() && !from.isBlank();
    }

    @Override
    public boolean enabled() {
        return enabled;
    }

    @Override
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
