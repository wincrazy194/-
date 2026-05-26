package com.hydro.iot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydro.iot.engine.BOGRiskEngine;
import com.hydro.iot.event.BogHighRiskEvent;
import com.hydro.iot.event.IotEventPublisher;
import lombok.Data;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class BOGRiskService {

    private static final Logger log = LoggerFactory.getLogger(BOGRiskService.class);

    @Autowired
    private BOGRiskEngine riskEngine;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public static class RiskCalcRequest {
        private double pressure;
        private double temperature;
        private double insulationFactor;
        private double currentLoad;
        private double maxPressure;

        public double getPressure() { return pressure; }
        public void setPressure(double pressure) { this.pressure = pressure; }
        public double getTemperature() { return temperature; }
        public void setTemperature(double temperature) { this.temperature = temperature; }
        public double getInsulationFactor() { return insulationFactor; }
        public void setInsulationFactor(double insulationFactor) { this.insulationFactor = insulationFactor; }
        public double getCurrentLoad() { return currentLoad; }
        public void setCurrentLoad(double currentLoad) { this.currentLoad = currentLoad; }
        public double getMaxPressure() { return maxPressure; }
        public void setMaxPressure(double maxPressure) { this.maxPressure = maxPressure; }
    }

    public static class RiskResult {
        private double score;
        private String level;
        private String suggestion;

        public double getScore() { return score; }
        public void setScore(double score) { this.score = score; }
        public String getLevel() { return level; }
        public void setLevel(String level) { this.level = level; }
        public String getSuggestion() { return suggestion; }
        public void setSuggestion(String suggestion) { this.suggestion = suggestion; }
    }

    public RiskResult assess(RiskCalcRequest request) {
        double score = riskEngine.calculateScore(
                request.getPressure(),
                request.getTemperature(),
                request.getInsulationFactor(),
                request.getCurrentLoad(),
                request.getMaxPressure()
        );

        RiskResult result = new RiskResult();
        result.setScore(score);
        String level = riskEngine.getRiskLevel(score);
        result.setLevel(level);

        if ("HIGH".equals(level)) {
            result.setSuggestion("极高风险：建议立即泄压或驶离高温路段，并通知应急小组。");
            pushHighRiskAlert(result);
        } else if ("MID".equals(level)) {
            result.setSuggestion("中等风险：请持续监控压力趋势，避免剧烈颠簸。");
        } else {
            result.setSuggestion("正常：当前储运状态安全。");
        }

        return result;
    }

    private void pushHighRiskAlert(RiskResult result) {
        try {
            Map<String, Object> alert = new HashMap<>();
            alert.put("type", "BOG_RISK_ALERT");
            alert.put("level", result.getLevel());
            alert.put("score", result.getScore());
            alert.put("suggestion", result.getSuggestion());
            alert.put("timestamp", System.currentTimeMillis());
            String json = objectMapper.writeValueAsString(alert);
            eventPublisher.publishEvent(new BogHighRiskEvent(this, json));
            log.warn("【BOG 红闪告警】 发布风险告警事件，score={}, level={}", result.getScore(), result.getLevel());
        } catch (Exception e) {
            log.error("【BOG 红闪告警】 发布事件异常", e);
        }
    }
}
