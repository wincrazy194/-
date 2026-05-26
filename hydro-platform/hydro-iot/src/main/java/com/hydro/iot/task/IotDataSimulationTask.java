package com.hydro.iot.task;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydro.iot.engine.BOGRiskEngine;
import com.hydro.iot.event.BogHighRiskEvent;
import com.hydro.iot.service.BOGRiskService;
import com.hydro.resource.entity.BizTank;
import com.hydro.resource.service.BizTankService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * IoT 传感器数据模拟任务
 * 每 30 秒更新储罐传感器读数，模拟真实波动
 * 同时触发 BOG 风险评估和告警规则检查
 */
@Component
public class IotDataSimulationTask {

    private static final Logger log = LoggerFactory.getLogger(IotDataSimulationTask.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private BizTankService tankService;

    @Autowired
    private BOGRiskEngine bogRiskEngine;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    private final Random random = new Random();

    /**
     * 每 30 秒执行一次，模拟传感器数据波动
     */
    @Scheduled(fixedRate = 30000, initialDelay = 10000)
    public void simulateSensorData() {
        try {
            List<BizTank> tanks = tankService.lambdaQuery()
                    .eq(BizTank::getDelFlag, 0)
                    .in(BizTank::getStatus, 0, 1)
                    .list();

            if (tanks.isEmpty()) {
                log.debug("【IoT 模拟】 无活跃储罐，跳过模拟");
                return;
            }

            log.info("【IoT 模拟】 开始模拟 {} 个储罐的传感器数据", tanks.size());

            for (BizTank tank : tanks) {
                simulateTank(tank);
            }
        } catch (Exception e) {
            log.error("【IoT 模拟】 传感器数据模拟异常", e);
        }
    }

    private void simulateTank(BizTank tank) {
        String tankType = tank.getTankType() != null ? tank.getTankType() : "";
        BigDecimal maxPressure = tank.getMaxPressure() != null ? tank.getMaxPressure() : BigDecimal.valueOf(35);
        BigDecimal insulationFactor = tank.getInsulationFactor() != null ? tank.getInsulationFactor() : BigDecimal.valueOf(0.02);

        // 根据罐体类型生成初始值
        double basePressure, baseTemp, baseLiquidLevel, baseBogRate, baseH2Conc;
        double pressureNoise, tempNoise;

        if (tankType.contains("液氢") || tankType.contains("LH2")) {
            // 液氢储罐: 约 1.0 MPa, -180°C ~ -200°C
            basePressure = tank.getCurrentPressure() != null ? tank.getCurrentPressure().doubleValue() : 1.0;
            baseTemp = tank.getCurrentTemperature() != null ? tank.getCurrentTemperature().doubleValue() : -190;
            baseLiquidLevel = tank.getCurrentLiquidLevel() != null ? tank.getCurrentLiquidLevel().doubleValue() : 75;
            baseBogRate = 0.3;
            baseH2Conc = 50;
            pressureNoise = random.nextGaussian() * 0.05;
            tempNoise = random.nextGaussian() * 2.0;
        } else if (tankType.contains("高压") || tankType.contains("气态")) {
            // 高压气态储罐: 约 28.5 MPa, 25°C
            basePressure = tank.getCurrentPressure() != null ? tank.getCurrentPressure().doubleValue() : 28.5;
            baseTemp = tank.getCurrentTemperature() != null ? tank.getCurrentTemperature().doubleValue() : 25;
            baseLiquidLevel = tank.getCurrentLiquidLevel() != null ? tank.getCurrentLiquidLevel().doubleValue() : 60;
            baseBogRate = 0.05;
            baseH2Conc = 30;
            pressureNoise = random.nextGaussian() * 0.3;
            tempNoise = random.nextGaussian() * 1.0;
        } else {
            // 默认通用储罐
            basePressure = tank.getCurrentPressure() != null ? tank.getCurrentPressure().doubleValue() : 5.0;
            baseTemp = tank.getCurrentTemperature() != null ? tank.getCurrentTemperature().doubleValue() : 20;
            baseLiquidLevel = tank.getCurrentLiquidLevel() != null ? tank.getCurrentLiquidLevel().doubleValue() : 50;
            baseBogRate = 0.1;
            baseH2Conc = 40;
            pressureNoise = random.nextGaussian() * 0.1;
            tempNoise = random.nextGaussian() * 1.5;
        }

        // 计算新值
        double newPressure = Math.max(0, basePressure + pressureNoise);
        double newTemp = baseTemp + tempNoise;
        // 液位缓慢下降（消耗模拟）
        double newLiquidLevel = Math.max(10, baseLiquidLevel - random.nextDouble() * 0.5);
        // BOG 率与压力和温度相关
        double pressureRatio = newPressure / maxPressure.doubleValue();
        double newBogRate = baseBogRate * (1 + pressureRatio * 0.5 + Math.max(0, newTemp + 200) * 0.001);
        // H2 浓度波动
        double newH2Conc = Math.max(0, baseH2Conc + random.nextGaussian() * 5);

        // 传感器状态判定
        int sensorStatus;
        if (pressureRatio > 0.95) {
            sensorStatus = 2; // 异常
        } else {
            sensorStatus = 1; // 正常
        }

        // 更新数据库
        tankService.updateSensorData(
                tank.getId(),
                BigDecimal.valueOf(newPressure).setScale(2, RoundingMode.HALF_UP),
                BigDecimal.valueOf(newTemp).setScale(2, RoundingMode.HALF_UP),
                BigDecimal.valueOf(newLiquidLevel).setScale(2, RoundingMode.HALF_UP),
                BigDecimal.valueOf(newBogRate).setScale(4, RoundingMode.HALF_UP),
                BigDecimal.valueOf(newH2Conc).setScale(2, RoundingMode.HALF_UP),
                sensorStatus
        );

        // 计算 BOG 风险
        double capacity = tank.getCapacity() != null ? tank.getCapacity().doubleValue() : 500;
        double currentLoad = capacity * (newLiquidLevel / 100.0);

        BOGRiskService.RiskResult riskResult = bogRiskServiceAssess(
                newPressure, newTemp, insulationFactor.doubleValue(), currentLoad, maxPressure.doubleValue()
        );

        // 高风险时发布告警事件
        if ("HIGH".equals(riskResult.getLevel())) {
            try {
                Map<String, Object> alert = new HashMap<>();
                alert.put("type", "BOG_RISK_ALERT");
                alert.put("tankId", tank.getId());
                alert.put("tankNo", tank.getTankNo());
                alert.put("level", riskResult.getLevel());
                alert.put("score", riskResult.getScore());
                alert.put("pressure", newPressure);
                alert.put("temperature", newTemp);
                alert.put("suggestion", riskResult.getSuggestion());
                alert.put("timestamp", System.currentTimeMillis());
                String json = objectMapper.writeValueAsString(alert);
                eventPublisher.publishEvent(new BogHighRiskEvent(this, json));
                log.warn("【IoT 模拟】 储罐 {} BOG 风险等级 HIGH, score={}", tank.getTankNo(), riskResult.getScore());
            } catch (Exception e) {
                log.error("【IoT 模拟】 发布 BOG 告警事件异常", e);
            }
        }

        log.info("【IoT 模拟】 储罐 {} | P={}MPa | T={}°C | 液位={}%% | BOG={}%%/h | H2={}ppm | 风险={}",
                tank.getTankNo(),
                String.format("%.2f", newPressure),
                String.format("%.1f", newTemp),
                String.format("%.1f", newLiquidLevel),
                String.format("%.3f", newBogRate),
                String.format("%.1f", newH2Conc),
                riskResult.getLevel());
    }

    /**
     * 直接调用 BOG 风险评估（避免 RiskCalcRequest 内部类的反射问题）
     */
    private BOGRiskService.RiskResult bogRiskServiceAssess(
            double pressure, double temperature, double insulationFactor,
            double currentLoad, double maxPressure) {

        double score = bogRiskEngine.calculateScore(
                pressure, temperature, insulationFactor, currentLoad, maxPressure
        );

        BOGRiskService.RiskResult result = new BOGRiskService.RiskResult();
        result.setScore(score);
        String level = bogRiskEngine.getRiskLevel(score);
        result.setLevel(level);

        if ("HIGH".equals(level)) {
            result.setSuggestion("极高风险：建议立即泄压或驶离高温路段，并通知应急小组。");
        } else if ("MID".equals(level)) {
            result.setSuggestion("中等风险：请持续监控压力趋势，避免剧烈颠簸。");
        } else {
            result.setSuggestion("正常：当前储运状态安全。");
        }

        return result;
    }
}
