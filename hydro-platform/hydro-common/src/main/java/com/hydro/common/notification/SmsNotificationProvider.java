package com.hydro.common.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 短信通知渠道 (模拟实现)
 *
 * 生产环境替换为真实 SDK (阿里云短信 / 腾讯云短信等)
 * 配置项: hydro.notification.sms.enabled = true
 */
@Component
public class SmsNotificationProvider implements NotificationProvider {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationProvider.class);

    @Value("${hydro.notification.sms.enabled:false}")
    private boolean enabled;

    @Value("${hydro.notification.sms.sign-name:氢储运平台}")
    private String signName;

    @Value("${hydro.notification.sms.template-id:SMS_000000}")
    private String templateId;

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.SMS;
    }

    @Override
    public boolean send(String target, String title, String content, String extraJson) {
        if (!enabled) {
            log.info("【短信通知】 (模拟) 接收人: {}, 标题: {}, 内容: {}", target, title, content);
            return true;
        }

        // TODO: 替换为真实短信 SDK
        // 示例: 阿里云短信
        // Config config = new Config().setAccessKeyId(accessKey).setAccessKeySecret(accessSecret);
        // Client client = new Client(config);
        // SendSmsRequest req = new SendSmsRequest()
        //     .setPhoneNumbers(target)
        //     .setSignName(signName)
        //     .setTemplateCode(templateId)
        //     .setTemplateParam("{\"title\":\"" + title + "\",\"content\":\"" + content + "\"}");
        // SendSmsResponse resp = client.sendSms(req);

        log.info("【短信通知】 已发送 -> 手机: {}, 签名: {}, 模板: {}, 内容: {}",
                target, signName, templateId, content);
        return true;
    }
}
