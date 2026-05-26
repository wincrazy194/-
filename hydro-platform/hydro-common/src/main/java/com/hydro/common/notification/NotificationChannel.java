package com.hydro.common.notification;

/**
 * 通知渠道枚举
 */
public enum NotificationChannel {
    /** 短信通知 */
    SMS,
    /** App 推送 (JPush/GeTui) */
    APP_PUSH,
    /** 站内消息 */
    IN_APP,
    /** 邮件通知 */
    EMAIL
}
