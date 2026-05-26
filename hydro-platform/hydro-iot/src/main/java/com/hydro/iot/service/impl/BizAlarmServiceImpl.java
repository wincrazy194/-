package com.hydro.iot.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.common.service.RedisService;
import com.hydro.iot.entity.BizAlarm;
import com.hydro.iot.mapper.BizAlarmMapper;
import com.hydro.iot.service.BizAlarmService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class BizAlarmServiceImpl extends ServiceImpl<BizAlarmMapper, BizAlarm> implements BizAlarmService {

    @Autowired(required = false)
    private RedisService redisService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleAlarm(Long alarmId, String remark, Long handlerUserId) {
        BizAlarm alarm = getById(alarmId);
        if (alarm == null) {
            throw new RuntimeException("告警记录不存在，ID: " + alarmId);
        }
        alarm.setStatus(1);
        alarm.setHandlerRemark(remark);
        alarm.setHandlerUserId(handlerUserId);
        alarm.setHandleTime(LocalDateTime.now());
        updateById(alarm);
        invalidateAlarmCache(alarm.getTenantId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void ignoreAlarm(Long alarmId, String remark, Long handlerUserId) {
        BizAlarm alarm = getById(alarmId);
        if (alarm == null) {
            throw new RuntimeException("告警记录不存在，ID: " + alarmId);
        }
        alarm.setStatus(2);
        alarm.setHandlerRemark(remark);
        alarm.setHandlerUserId(handlerUserId);
        alarm.setHandleTime(LocalDateTime.now());
        updateById(alarm);
        invalidateAlarmCache(alarm.getTenantId());
    }

    private void invalidateAlarmCache(Long tenantId) {
        if (redisService == null || tenantId == null) return;
        redisService.deleteByPattern("report:security:" + tenantId + "*");
    }
}
