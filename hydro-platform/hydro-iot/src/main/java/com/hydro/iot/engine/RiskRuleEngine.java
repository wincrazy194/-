package com.hydro.iot.engine;

import com.hydro.iot.entity.BizAlarm;
import com.hydro.iot.entity.BizAlarmRule;
import com.hydro.iot.service.BizAlarmRuleService;
import com.hydro.iot.service.BizAlarmService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class RiskRuleEngine {
    private static final Logger log = LoggerFactory.getLogger(RiskRuleEngine.class);

    // 硬编码的安全阈值（仅作为默认值，当无自定义规则时使用）
    private static final double DEFAULT_MAX_PRESSURE = 35.0;
    private static final double DEFAULT_MAX_TEMP = 60.0;
    private static final double DEFAULT_MAX_SPEED = 80.0;

    @Autowired
    private BizAlarmService alarmService;
    @Autowired
    private BizAlarmRuleService alarmRuleService;

    /**
     * 实时超压规则检测（优先匹配自定义规则，无规则时使用默认阈值）
     */
    public void evaluatePressure(Long tenantId, String deviceId, double currentPressure) {
        List<BizAlarmRule> rules = alarmRuleService.matchRules(tenantId, "PRESSURE", null);
        if (rules.isEmpty()) {
            // 使用默认阈值
            if (currentPressure > DEFAULT_MAX_PRESSURE) {
                if (!persistAlarm(tenantId, deviceId, "PRESSURE", currentPressure, DEFAULT_MAX_PRESSURE, 2, "储罐压力超压告警")) {
                    log.error("Failed to persist PRESSURE alarm for device {}", deviceId);
                }
            }
        } else {
            for (BizAlarmRule rule : rules) {
                if (alarmRuleService.evaluateRule(rule, currentPressure)) {
                    if (!persistAlarm(tenantId, deviceId, "PRESSURE", currentPressure, rule.getThresholdValue().doubleValue(),
                            rule.getAlarmLevel(), rule.getRuleName())) {
                        log.error("Failed to persist PRESSURE alarm for device {}", deviceId);
                    }
                }
            }
        }
    }

    /**
     * 实时超温规则检测
     */
    public void evaluateTemperature(Long tenantId, String deviceId, double currentTemp) {
        List<BizAlarmRule> rules = alarmRuleService.matchRules(tenantId, "TEMP", null);
        if (rules.isEmpty()) {
            if (currentTemp > DEFAULT_MAX_TEMP) {
                if (!persistAlarm(tenantId, deviceId, "TEMP", currentTemp, DEFAULT_MAX_TEMP, 2, "储罐超温告警")) {
                    log.error("Failed to persist TEMP alarm for device {}", deviceId);
                }
            }
        } else {
            for (BizAlarmRule rule : rules) {
                if (alarmRuleService.evaluateRule(rule, currentTemp)) {
                    if (!persistAlarm(tenantId, deviceId, "TEMP", currentTemp, rule.getThresholdValue().doubleValue(),
                            rule.getAlarmLevel(), rule.getRuleName())) {
                        log.error("Failed to persist TEMP alarm for device {}", deviceId);
                    }
                }
            }
        }
    }

    /**
     * 超速规则检测
     */
    public void evaluateSpeed(Long tenantId, String deviceId, double currentSpeed) {
        List<BizAlarmRule> rules = alarmRuleService.matchRules(tenantId, "SPEED", null);
        if (rules.isEmpty()) {
            if (currentSpeed > DEFAULT_MAX_SPEED) {
                if (!persistAlarm(tenantId, deviceId, "SPEED", currentSpeed, DEFAULT_MAX_SPEED, 1, "车辆超速告警")) {
                    log.error("Failed to persist SPEED alarm for device {}", deviceId);
                }
            }
        } else {
            for (BizAlarmRule rule : rules) {
                if (alarmRuleService.evaluateRule(rule, currentSpeed)) {
                    if (!persistAlarm(tenantId, deviceId, "SPEED", currentSpeed, rule.getThresholdValue().doubleValue(),
                            rule.getAlarmLevel(), rule.getRuleName())) {
                        log.error("Failed to persist SPEED alarm for device {}", deviceId);
                    }
                }
            }
        }
    }

    /**
     * 使用自定义规则引擎统一评估
     */
    public void evaluateByRules(Long tenantId, String deviceId, String alarmType, double currentValue) {
        List<BizAlarmRule> rules = alarmRuleService.matchRules(tenantId, alarmType, null);
        for (BizAlarmRule rule : rules) {
            if (alarmRuleService.evaluateRule(rule, currentValue)) {
                if (!persistAlarm(tenantId, deviceId, alarmType, currentValue, rule.getThresholdValue().doubleValue(),
                        rule.getAlarmLevel(), rule.getRuleName())) {
                    log.error("Failed to persist {} alarm for device {}", alarmType, deviceId);
                }
            }
        }
    }

    boolean persistAlarm(Long tenantId, String deviceId, String alarmType,
                         double value, double threshold, int level, String content) {
        try {
            BizAlarm alarm = new BizAlarm();
            alarm.setTenantId(tenantId);
            alarm.setAlarmType(alarmType);
            alarm.setAlarmLevel(level);
            alarm.setAlarmContent(content + " [设备:" + deviceId + ", 当前值:" + value + ", 阈值:" + threshold + "]");
            alarm.setAlarmValue(value);
            alarm.setThresholdValue(threshold);
            alarm.setStatus(0); // 未处理
            alarm.setCreateTime(LocalDateTime.now());
            alarmService.save(alarm);
            log.warn("🚨 告警已入库: type={}, deviceId={}, value={}, level={}", alarmType, deviceId, value, level);
            return true;
        } catch (Exception e) {
            log.error("告警入库失败: {}", e.getMessage(), e);
            return false;
        }
    }
}
