package com.hydro.app;

import com.hydro.common.notification.*;
import com.hydro.iot.event.BogHighRiskEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * BOG 高风险告警 → 多渠道通知桥接器
 *
 * 当 BOG 风险引擎判定 HIGH 级别时，自动触发:
 * 1. 短信通知 (值班人员)
 * 2. App 推送 (值班人员)
 * 3. 站内消息 (值班人员)
 */
@Component
public class BogAlertNotificationBridge {

    private static final Logger log = LoggerFactory.getLogger(BogAlertNotificationBridge.class);

    @Value("${hydro.notification.duty-phone:13800000000}")
    private String dutyPhone;

    @Value("${hydro.notification.duty-user-id:1}")
    private Long dutyUserId;

    private final ApplicationEventPublisher eventPublisher;
    private final WebSocketIotHandler webSocketHandler;

    public BogAlertNotificationBridge(ApplicationEventPublisher eventPublisher,
                                      WebSocketIotHandler webSocketHandler) {
        this.eventPublisher = eventPublisher;
        this.webSocketHandler = webSocketHandler;
    }

    @EventListener
    public void onBogHighRisk(BogHighRiskEvent event) {
        log.warn("【告警通知桥接】 收到 BOG 高风险事件，触发多渠道通知");

        String content = "BOG 风险等级: HIGH, " + event.getAlertJson();

        // WebSocket 实时推送（Dashboard 看板实时刷新）
        webSocketHandler.broadcastAlert(event.getAlertJson());

        // 短信通知
        NotificationEvent smsEvent = new NotificationEvent(
                this, "【紧急】BOG 风险告警", content, NotificationChannel.SMS);
        smsEvent.setPhone(dutyPhone);
        eventPublisher.publishEvent(smsEvent);

        // App 推送
        NotificationEvent pushEvent = new NotificationEvent(
                this, "BOG 风险告警", content, NotificationChannel.APP_PUSH);
        pushEvent.setUserId(dutyUserId);
        eventPublisher.publishEvent(pushEvent);

        // 站内消息
        NotificationEvent inAppEvent = new NotificationEvent(
                this, "BOG 风险告警", content, NotificationChannel.IN_APP);
        inAppEvent.setUserId(dutyUserId);
        eventPublisher.publishEvent(inAppEvent);

        log.info("【告警通知桥接】 已触发 WebSocket + SMS + App Push + 站内消息通知");
    }
}
