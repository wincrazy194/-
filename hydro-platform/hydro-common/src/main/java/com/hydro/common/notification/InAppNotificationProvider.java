package com.hydro.common.notification;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.hydro.common.notification.mapper.NotificationRecordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 站内消息通知渠道 (MySQL 持久化 + 内存缓存)
 */
@Component
public class InAppNotificationProvider implements NotificationProvider {

    private static final Logger log = LoggerFactory.getLogger(InAppNotificationProvider.class);

    @Autowired
    private NotificationRecordMapper recordMapper;

    /** 按用户 ID 分组存储消息（内存缓存，用于 send 后立即查询） */
    private final Map<Long, List<InAppMessage>> userMessages = new ConcurrentHashMap<>();

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.IN_APP;
    }

    @Override
    public boolean send(String target, String title, String content, String extraJson) {
        Long userId;
        try {
            userId = Long.parseLong(target);
        } catch (NumberFormatException e) {
            log.warn("【站内消息】 无效的用户 ID: {}", target);
            return false;
        }

        // NotificationPersistListener 已异步插入 biz_notification_record，
        // 这里查询已有的记录（同一用户/标题/内容/渠道的最新记录）复用其 ID
        LambdaQueryWrapper<NotificationRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationRecord::getChannel, "IN_APP")
               .eq(NotificationRecord::getTarget, target)
               .eq(NotificationRecord::getTitle, title)
               .eq(NotificationRecord::getContent, content)
               .orderByDesc(NotificationRecord::getId)
               .last("LIMIT 1");
        NotificationRecord existingRecord = recordMapper.selectOne(wrapper);

        InAppMessage msg = new InAppMessage();
        if (existingRecord != null) {
            msg.setId(existingRecord.getId());
        } else {
            // 极端情况：listener 尚未插入，使用负 ID 标记为纯内存记录
            msg.setId(-System.currentTimeMillis());
        }
        msg.setUserId(userId);
        msg.setTitle(title);
        msg.setContent(content);
        msg.setExtraJson(extraJson);
        msg.setMsgType(existingRecord != null ? existingRecord.getMsgType() : "SYSTEM");
        msg.setCreateTime(LocalDateTime.now());
        msg.setRead(false);

        userMessages.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(msg);
        log.info("【站内消息】 已发送 -> 用户: {}, 标题: {}", userId, title);
        return true;
    }

    /**
     * 查询用户站内消息（DB 为主 + 内存缓存补充）
     */
    public List<InAppMessage> getByUserId(Long userId) {
        // 1. 从数据库查询
        LambdaQueryWrapper<NotificationRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationRecord::getChannel, "IN_APP")
               .eq(NotificationRecord::getTarget, userId.toString())
               .orderByDesc(NotificationRecord::getId);
        List<NotificationRecord> records = recordMapper.selectList(wrapper);

        // 去重（按 ID）并转为 InAppMessage
        Map<Long, InAppMessage> messageMap = new LinkedHashMap<>();
        for (NotificationRecord r : records) {
            if (messageMap.containsKey(r.getId())) continue;

            InAppMessage msg = new InAppMessage();
            msg.setId(r.getId());
            msg.setUserId(userId);
            msg.setTitle(r.getTitle());
            msg.setContent(r.getContent());
            msg.setExtraJson(r.getExtraJson());
            msg.setCreateTime(r.getCreateTime());
            msg.setMsgType(r.getMsgType());
            msg.setChannel("IN_APP");
            msg.setRead(r.getIsRead() != null && r.getIsRead() == 1);
            messageMap.put(r.getId(), msg);
        }

        // 2. 合并内存中尚未持久化的消息（负 ID）
        List<InAppMessage> memMessages = userMessages.getOrDefault(userId, Collections.emptyList());
        for (InAppMessage m : memMessages) {
            if (m.getId() < 0 && !messageMap.containsKey(m.getId())) {
                messageMap.put(m.getId(), m);
            }
        }

        List<InAppMessage> result = new ArrayList<>(messageMap.values());
        result.sort(Comparator.comparing(InAppMessage::getId).reversed());
        return result;
    }

    /**
     * 标记消息为已读
     */
    public void markAsRead(Long userId, Long messageId) {
        if (messageId > 0) {
            // 更新数据库 is_read 字段
            try {
                UpdateWrapper<NotificationRecord> updateWrapper = new UpdateWrapper<>();
                updateWrapper.eq("id", messageId).set("is_read", 1);
                recordMapper.update(null, updateWrapper);
            } catch (Exception e) {
                log.warn("【站内消息】 更新读状态失败: {}", e.getMessage());
            }
        }

        // 同时更新内存缓存
        List<InAppMessage> msgs = userMessages.get(userId);
        if (msgs != null) {
            msgs.forEach(m -> {
                if (m.getId().equals(messageId)) m.setRead(true);
            });
        }
    }

    /**
     * 批量标记消息为已读
     */
    public void markAllRead(Long userId) {
        // 更新数据库
        try {
            UpdateWrapper<NotificationRecord> updateWrapper = new UpdateWrapper<>();
            updateWrapper.eq("channel", "IN_APP").eq("target", userId.toString()).set("is_read", 1);
            recordMapper.update(null, updateWrapper);
        } catch (Exception e) {
            log.warn("【站内消息】 批量标记已读失败: {}", e.getMessage());
        }

        // 更新内存缓存
        List<InAppMessage> msgs = userMessages.get(userId);
        if (msgs != null) {
            msgs.forEach(m -> m.setRead(true));
        }
    }

    /**
     * 删除站内消息
     */
    public void deleteMessage(Long userId, Long messageId) {
        try {
            NotificationRecord record = recordMapper.selectById(messageId);
            if (record == null || !String.valueOf(userId).equals(record.getTarget())) {
                log.warn("【站内消息】 用户 {} 无权删除消息 {}", userId, messageId);
                return;
            }
            recordMapper.deleteById(messageId);
        } catch (Exception e) {
            log.warn("【站内消息】 删除消息失败: {}", e.getMessage());
        }

        // 从内存缓存移除
        List<InAppMessage> msgs = userMessages.get(userId);
        if (msgs != null) {
            msgs.removeIf(m -> m.getId().equals(messageId));
        }
    }

    /**
     * 查询用户未读消息数
     */
    public int getUnreadCount(Long userId) {
        long unread = recordMapper.selectCount(new LambdaQueryWrapper<NotificationRecord>()
                .eq(NotificationRecord::getChannel, "IN_APP")
                .eq(NotificationRecord::getTarget, userId.toString())
                .and(w -> w.isNull(NotificationRecord::getIsRead).or().eq(NotificationRecord::getIsRead, 0)));
        return (int) unread;
    }

    public static class InAppMessage {
        private Long id;
        private Long userId;
        private String title;
        private String content;
        private String extraJson;
        private String msgType;
        private String channel;
        private LocalDateTime createTime;
        private boolean isRead;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public String getExtraJson() { return extraJson; }
        public void setExtraJson(String extraJson) { this.extraJson = extraJson; }
        public String getMsgType() { return msgType; }
        public void setMsgType(String msgType) { this.msgType = msgType; }
        public String getChannel() { return channel; }
        public void setChannel(String channel) { this.channel = channel; }
        public LocalDateTime getCreateTime() { return createTime; }
        public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
        public boolean isRead() { return isRead; }
        public void setRead(boolean read) { isRead = read; }
    }
}
