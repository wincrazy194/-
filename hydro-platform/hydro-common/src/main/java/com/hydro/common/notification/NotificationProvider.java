package com.hydro.common.notification;

/**
 * 通知渠道提供者抽象接口
 * 实现类: SmsNotificationProvider, AppPushNotificationProvider, InAppNotificationProvider
 */
public interface NotificationProvider {

    /**
     * 获取支持的渠道类型
     */
    NotificationChannel getChannel();

    /**
     * 发送通知
     *
     * @param target  接收人标识 (手机号/用户ID)
     * @param title   标题
     * @param content 内容
     * @param extraJson 扩展数据
     * @return 是否发送成功
     */
    boolean send(String target, String title, String content, String extraJson);
}
