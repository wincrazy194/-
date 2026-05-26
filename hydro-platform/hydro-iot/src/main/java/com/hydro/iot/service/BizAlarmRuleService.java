package com.hydro.iot.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hydro.iot.entity.BizAlarmRule;

import java.util.List;

public interface BizAlarmRuleService extends IService<BizAlarmRule> {

    /**
     * 获取租户下所有启用的告警规则
     */
    List<BizAlarmRule> getActiveRules(Long tenantId);

    /**
     * 根据告警类型和设备类型匹配规则
     */
    List<BizAlarmRule> matchRules(Long tenantId, String alarmType, String deviceType);

    /**
     * 校验告警值是否触发规则
     * @return true=触发告警
     */
    boolean evaluateRule(BizAlarmRule rule, double currentValue);
}
