package com.hydro.common.notification;

import com.baomidou.mybatisplus.extension.service.IService;
import java.util.List;

/**
 * 用户通知偏好服务
 */
public interface NotificationPreferenceService extends IService<NotificationPreference> {

    /**
     * 查询用户的所有通知偏好
     */
    List<NotificationPreference> getByUserId(Long userId);

    /**
     * 检查用户是否开启了某渠道的通知
     */
    boolean isChannelEnabled(Long userId, NotificationChannel channel);

    /**
     * 更新用户的通知偏好
     */
    void updatePreference(Long userId, NotificationChannel channel, boolean enabled);

    /**
     * 一键设置用户所有渠道的偏好（全开/全关）
     */
    void updateAll(Long userId, boolean enabled);
}
