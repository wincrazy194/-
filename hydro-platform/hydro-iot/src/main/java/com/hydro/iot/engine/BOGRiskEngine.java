package com.hydro.iot.engine;

import com.hydro.common.service.SysConfigService;
import com.hydro.common.service.impl.SysConfigServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * BOG (Boil-Off Gas) 风险评估引擎
 * 阈值参数从配置中心动态读取，支持热更新
 */
@Component
public class BOGRiskEngine {
    private static final Logger log = LoggerFactory.getLogger(BOGRiskEngine.class);

    @Autowired
    private SysConfigService sysConfigService;

    private volatile double pressureWeight = 0.6;
    private volatile double temperatureWeight = 0.4;
    private volatile double highThreshold = 80;
    private volatile double midThreshold = 40;
    private volatile double overpressureMpa = 35.0;

    @PostConstruct
    public void loadThresholds() {
        try {
            pressureWeight = parseDouble("BOG_RISK", "pressure_weight", 0.6);
            temperatureWeight = parseDouble("BOG_RISK", "temperature_weight", 0.4);
            highThreshold = parseDouble("BOG_RISK", "high_threshold", 80);
            midThreshold = parseDouble("BOG_RISK", "mid_threshold", 40);
            overpressureMpa = parseDouble("BOG_RISK", "overpressure_mpa", 35.0);
        } catch (Exception e) {
            // 配置尚未初始化，使用默认值
        }
    }

    @EventListener(SysConfigServiceImpl.ConfigChangeEvent.class)
    public void onConfigChange(SysConfigServiceImpl.ConfigChangeEvent event) {
        if ("BOG_RISK".equals(event.getGroup())) {
            loadThresholds();
        }
    }

    private double parseDouble(String group, String key, double defaultVal) {
        String v = sysConfigService.getValue(group, key);
        return v != null ? Double.parseDouble(v) : defaultVal;
    }

    /**
     * 计算风险得分 (0-100)
     */
    public double calculateScore(double pressure, double temperature, double insulationFactor, double currentLoad, double maxPressure) {
        double pressureRatio = pressure / maxPressure;
        double pressureScore = Math.min(100, pressureRatio * 100);
        double tempScore = Math.max(0, Math.min(100, (temperature + 253) * 0.5));
        double loadFactor = 1.0 + (currentLoad / 500.0);

        double finalScore = (pressureScore * pressureWeight + tempScore * temperatureWeight)
                * (1.0 + insulationFactor * 5) * loadFactor;

        log.debug("BOG Risk Calc: P={}, T={}, Load={}, Score={}", pressure, temperature, currentLoad, finalScore);
        return Math.min(100, finalScore);
    }

    public String getRiskLevel(double score) {
        if (score >= highThreshold) return "HIGH";
        if (score >= midThreshold) return "MID";
        return "LOW";
    }

    public double getOverpressureMpa() { return overpressureMpa; }
}
