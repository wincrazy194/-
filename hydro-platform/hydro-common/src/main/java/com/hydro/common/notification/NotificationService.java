package com.hydro.common.notification;

/**
 * 通知服务接口
 */
public interface NotificationService {

    /**
     * 发送单渠道通知
     */
    void send(NotificationEvent event);

    /**
     * 发送多渠道通知 (同时发送到指定渠道)
     *
     * @param title    标题
     * @param content  内容
     * @param channels 目标渠道列表
     * @param phone    手机号 (短信用)
     * @param userId   用户ID (App推送/站内消息用)
     */
    void sendMulti(String title, String content, NotificationChannel[] channels, String phone, Long userId);

    /**
     * 发送紧急告警通知 (短信 + App 推送 + 站内消息)
     *
     * @param title   告警标题
     * @param content 告警内容
     * @param phone   值班人员手机号
     * @param userId  值班人员用户ID
     */
    void sendEmergencyAlert(String title, String content, String phone, Long userId);
}
