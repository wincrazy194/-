package com.hydro.common.notification;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydro.common.notification.mapper.NotificationRecordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 通知事件持久化与分发监听器
 *
 * 监听 NotificationEvent，路由到对应渠道，并写入 MySQL 审计日志
 */
@Component
public class NotificationPersistListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationPersistListener.class);

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRecordMapper recordMapper;

    @Autowired
    private InAppNotificationProvider inAppProvider;

    @Autowired
    private NotificationPreferenceService preferenceService;

    @Value("${hydro.notification.duty-phone:13800000000}")
    private String dutyPhone;

    @Value("${hydro.notification.duty-user-id:1}")
    private Long dutyUserId;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 处理通知事件
     */
    @EventListener
    @Async
    public void onNotification(NotificationEvent event) {
        String target = event.getPhone() != null ? event.getPhone()
                : (event.getUserId() != null ? event.getUserId().toString() : "unknown");

        // 检查用户通知偏好
        if (event.getUserId() != null && !preferenceService.isChannelEnabled(event.getUserId(), event.getChannel())) {
            log.info("【通知过滤】 用户 {} 已关闭 {} 渠道通知，跳过发送", event.getUserId(), event.getChannel());
            return;
        }

        // 记录发送前状态
        NotificationRecord record = new NotificationRecord();
        record.setTitle(event.getTitle());
        record.setContent(event.getContent());
        record.setChannel(event.getChannel().name());
        record.setTarget(target);
        record.setMsgType(event.getMsgType());
        record.setExtraJson(event.getExtraJson());
        record.setIsRead(0);
        record.setStatus(0);
        record.setCreateTime(LocalDateTime.now());

        try {
            notificationService.send(event);
            record.setStatus(1); // 成功
        } catch (Exception e) {
            record.setStatus(2); // 失败
            record.setErrorMsg(e.getMessage());
            log.error("【通知持久化】 发送失败: {}", e.getMessage(), e);
        }

        // 写入 MySQL 审计日志
        try {
            recordMapper.insert(record);
        } catch (Exception e) {
            log.error("【通知持久化】 记录写入失败: {}", e.getMessage());
        }
    }

    /**
     * 提供查询用户站内消息
     */
    public InAppNotificationProvider.InAppMessage[] getUserMessages(Long userId) {
        return inAppProvider.getByUserId(userId).toArray(new InAppNotificationProvider.InAppMessage[0]);
    }

    /**
     * 标记站内消息为已读
     */
    public void markMessageRead(Long userId, Long messageId) {
        inAppProvider.markAsRead(userId, messageId);
    }

    /**
     * 查询用户未读消息数
     */
    public int getUnreadCount(Long userId) {
        return inAppProvider.getUnreadCount(userId);
    }

    /**
     * 批量标记站内消息为已读
     */
    public void markMessagesRead(Long userId, List<Long> messageIds) {
        for (Long messageId : messageIds) {
            inAppProvider.markAsRead(userId, messageId);
        }
    }

    /**
     * 全部标记为已读
     */
    public void markAllRead(Long userId) {
        inAppProvider.markAllRead(userId);
    }

    /**
     * 删除站内消息
     */
    public void deleteMessage(Long userId, Long messageId) {
        inAppProvider.deleteMessage(userId, messageId);
    }
}
