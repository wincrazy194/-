package com.hydro.common.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 通知服务实现
 * 路由到具体的渠道提供者发送通知
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);

    @Autowired
    private List<NotificationProvider> providers;

    private Map<NotificationChannel, NotificationProvider> providerMap;

    private Map<NotificationChannel, NotificationProvider> getProviderMap() {
        if (providerMap == null) {
            providerMap = providers.stream()
                    .collect(Collectors.toMap(NotificationProvider::getChannel, p -> p, (a, b) -> a));
        }
        return providerMap;
    }

    @Override
    public void send(NotificationEvent event) {
        NotificationProvider provider = getProviderMap().get(event.getChannel());
        if (provider == null) {
            log.error("【通知服务】 未找到渠道提供者: {}", event.getChannel());
            return;
        }

        String target = event.getPhone() != null ? event.getPhone()
                : (event.getUserId() != null ? event.getUserId().toString() : "unknown");

        boolean success = provider.send(target, event.getTitle(), event.getContent(), event.getExtraJson());

        log.info("【通知服务】 {} -> 渠道: {}, 目标: {}, 结果: {}",
                success ? "成功" : "失败", event.getChannel(), target, success);
    }

    @Override
    public void sendMulti(String title, String content, NotificationChannel[] channels, String phone, Long userId) {
        for (NotificationChannel channel : channels) {
            NotificationEvent event = new NotificationEvent(this, title, content, channel);
            event.setPhone(phone);
            event.setUserId(userId);
            send(event);
        }
    }

    @Override
    public void sendEmergencyAlert(String title, String content, String phone, Long userId) {
        log.warn("【紧急告警】 发送多渠道紧急通知: {}", title);
        sendMulti(title, content, new NotificationChannel[]{
                NotificationChannel.SMS,
                NotificationChannel.APP_PUSH,
                NotificationChannel.IN_APP
        }, phone, userId);
    }
}
