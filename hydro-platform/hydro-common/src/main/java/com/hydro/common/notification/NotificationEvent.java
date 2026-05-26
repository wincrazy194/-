package com.hydro.common.notification;

import org.springframework.context.ApplicationEvent;

/**
 * 多渠道通知事件
 * 供业务模块发布，由 NotificationPersistListener 消费
 */
public class NotificationEvent extends ApplicationEvent {

    /** 通知标题 */
    private final String title;

    /** 通知内容 */
    private final String content;

    /** 通知渠道 (可多个) */
    private final NotificationChannel channel;

    /** 接收人手机号 (短信渠道用) */
    private String phone;

    /** 接收人用户 ID (App 推送/站内消息用) */
    private Long userId;

    /** 扩展数据 (JSON) */
    private String extraJson;

    /** 消息类型: ORDER / ALARM / SYSTEM / DEMAND / CERTIFICATE */
    private String msgType;

    public NotificationEvent(Object source, String title, String content, NotificationChannel channel) {
        super(source);
        this.title = title;
        this.content = content;
        this.channel = channel;
    }

    public String getTitle() { return title; }
    public String getContent() { return content; }
    public NotificationChannel getChannel() { return channel; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getExtraJson() { return extraJson; }
    public void setExtraJson(String extraJson) { this.extraJson = extraJson; }
    public String getMsgType() { return msgType; }
    public void setMsgType(String msgType) { this.msgType = msgType; }

    /**
     * 创建批量通知事件 (同时发送到多个渠道)
     */
    public static NotificationEvent forAllChannels(Object source, String title, String content) {
        NotificationEvent event = new NotificationEvent(source, title, content, NotificationChannel.IN_APP);
        return event;
    }
}
