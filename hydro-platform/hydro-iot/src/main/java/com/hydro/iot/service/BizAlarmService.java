package com.hydro.iot.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.iot.entity.BizAlarm;

public interface BizAlarmService extends IService<BizAlarm> {
    /**
     * 处理告警
     */
    void handleAlarm(Long alarmId, String remark, Long handlerUserId);

    /**
     * 忽略告警
     */
    void ignoreAlarm(Long alarmId, String remark, Long handlerUserId);
}
