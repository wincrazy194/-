package com.hydro.common.notification;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.common.notification.mapper.NotificationPreferenceMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationPreferenceServiceImpl extends ServiceImpl<NotificationPreferenceMapper, NotificationPreference>
        implements NotificationPreferenceService {

    private static final Logger log = LoggerFactory.getLogger(NotificationPreferenceServiceImpl.class);

    @Override
    public List<NotificationPreference> getByUserId(Long userId) {
        return list(new LambdaQueryWrapper<NotificationPreference>()
                .eq(NotificationPreference::getUserId, userId));
    }

    @Override
    public boolean isChannelEnabled(Long userId, NotificationChannel channel) {
        // 默认开启，如果用户显式配置了则按配置
        LambdaQueryWrapper<NotificationPreference> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationPreference::getUserId, userId)
               .eq(NotificationPreference::getChannel, channel.name());
        NotificationPreference pref = getOne(wrapper, false);
        if (pref == null) {
            return true; // 默认开启
        }
        return pref.getEnabled() == 1;
    }

    @Override
    public void updatePreference(Long userId, NotificationChannel channel, boolean enabled) {
        LambdaQueryWrapper<NotificationPreference> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NotificationPreference::getUserId, userId)
               .eq(NotificationPreference::getChannel, channel.name());
        NotificationPreference existing = getOne(wrapper, false);
        if (existing != null) {
            existing.setEnabled(enabled ? 1 : 0);
            existing.setUpdateTime(LocalDateTime.now());
            updateById(existing);
        } else {
            NotificationPreference pref = new NotificationPreference();
            pref.setUserId(userId);
            pref.setChannel(channel.name());
            pref.setEnabled(enabled ? 1 : 0);
            pref.setCreateTime(LocalDateTime.now());
            pref.setUpdateTime(LocalDateTime.now());
            save(pref);
        }
        log.info("【通知偏好】 userId={} 设置 {}={}", userId, channel.name(), enabled ? "开启" : "关闭");
    }

    @Override
    @Transactional
    public void updateAll(Long userId, boolean enabled) {
        for (NotificationChannel channel : NotificationChannel.values()) {
            updatePreference(userId, channel, enabled);
        }
    }
}
