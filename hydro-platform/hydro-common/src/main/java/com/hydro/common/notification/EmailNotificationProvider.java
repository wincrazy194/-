package com.hydro.common.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * 邮件通知渠道
 *
 * 配置示例 (application.yml):
 * hydro:
 *   notification:
 *     email:
 *       enabled: true
 *       from: noreply@hydro-platform.com
 * spring:
 *   mail:
 *     host: smtp.example.com
 *     port: 465
 *     username: noreply@hydro-platform.com
 *     password: your-password
 */
@Component
public class EmailNotificationProvider implements NotificationProvider {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationProvider.class);

    @Value("${hydro.notification.email.enabled:false}")
    private boolean enabled;

    @Value("${hydro.notification.email.from:}")
    private String from;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public boolean send(String target, String title, String content, String extraJson) {
        if (!enabled) {
            log.info("【邮件通知】 未启用 (hydro.notification.email.enabled=false), 标题: {}, 目标: {}", title, target);
            return false;
        }

        if (mailSender == null) {
            log.warn("【邮件通知】 JavaMailSender 未配置，无法发送邮件");
            return false;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(target);
            message.setSubject(title);
            message.setText(content);
            mailSender.send(message);
            log.info("【邮件通知】 已发送 -> 收件人: {}, 标题: {}", target, title);
            return true;
        } catch (Exception e) {
            log.error("【邮件通知】 发送失败: {}", e.getMessage(), e);
            return false;
        }
    }
}
