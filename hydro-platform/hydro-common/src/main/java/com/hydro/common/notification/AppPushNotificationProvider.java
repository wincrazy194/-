package com.hydro.common.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * App 推送通知渠道 (模拟实现)
 *
 * 生产环境替换为真实 SDK (极光推送 JPush / 个推 GeTui)
 * 配置项: hydro.notification.push.enabled = true
 */
@Component
public class AppPushNotificationProvider implements NotificationProvider {

    private static final Logger log = LoggerFactory.getLogger(AppPushNotificationProvider.class);

    @Value("${hydro.notification.push.enabled:false}")
    private boolean enabled;

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.APP_PUSH;
    }

    @Override
    public boolean send(String target, String title, String content, String extraJson) {
        if (!enabled) {
            log.info("【App 推送】 (模拟) 用户ID: {}, 标题: {}, 内容: {}", target, title, content);
            return true;
        }

        // TODO: 替换为真实推送 SDK
        // 示例: JPush
        // JPushClient client = new JPushClient(appKey, masterSecret);
        // PushPayload payload = PushPayload.newBuilder()
        //     .setPlatform(Platform.all())
        //     .setAudience(Audience.alias(target))
        //     .setNotification(Notification.alert(content))
        //     .build();
        // PushResult result = client.sendPush(payload);

        log.info("【App 推送】 已发送 -> 用户: {}, 标题: {}, 内容: {}", target, title, content);
        return true;
    }
}
