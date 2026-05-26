package com.hydro.iot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hydro.iot.entity.BizAlarmRule;
import com.hydro.iot.mapper.BizAlarmRuleMapper;
import com.hydro.iot.service.BizAlarmRuleService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

@Service
public class BizAlarmRuleServiceImpl extends ServiceImpl<BizAlarmRuleMapper, BizAlarmRule> implements BizAlarmRuleService {

    @Override
    public List<BizAlarmRule> getActiveRules(Long tenantId) {
        LambdaQueryWrapper<BizAlarmRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizAlarmRule::getTenantId, tenantId)
               .eq(BizAlarmRule::getStatus, 1)
               .orderByDesc(BizAlarmRule::getCreateTime);
        return this.list(wrapper);
    }

    @Override
    public List<BizAlarmRule> matchRules(Long tenantId, String alarmType, String deviceType) {
        LambdaQueryWrapper<BizAlarmRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BizAlarmRule::getTenantId, tenantId)
               .eq(BizAlarmRule::getStatus, 1)
               .eq(BizAlarmRule::getAlarmType, alarmType)
               // deviceType为null或匹配的规则
               .and(w -> w.isNull(BizAlarmRule::getDeviceType)
                          .or()
                          .eq(BizAlarmRule::getDeviceType, deviceType))
               .orderByAsc(BizAlarmRule::getAlarmLevel); // 严重规则优先
        return this.list(wrapper);
    }

    @Override
    public boolean evaluateRule(BizAlarmRule rule, double currentValue) {
        BigDecimal value = rule.getThresholdValue();
        if (value == null) return false;

        String condition = rule.getCondition();
        switch (condition) {
            case "GT":
                return currentValue > value.doubleValue();
            case "LT":
                return currentValue < value.doubleValue();
            case "EQ":
                return Math.abs(currentValue - value.doubleValue()) < 0.0001;
            case "BETWEEN":
                BigDecimal upper = rule.getThresholdValue2();
                if (upper == null) return false;
                return currentValue >= value.doubleValue() && currentValue <= upper.doubleValue();
            default:
                return false;
        }
    }
}
